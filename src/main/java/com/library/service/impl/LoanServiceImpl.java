package com.library.service.impl;

import com.library.domain.exception.BusinessRuleException;
import com.library.domain.exception.NotFoundException;
import com.library.domain.exception.ValidationException;
import com.library.domain.model.BookCopy;
import com.library.domain.model.Loan;
import com.library.domain.enums.LoanStatus;
import com.library.domain.model.Member;
import com.library.repository.BookCopyRepository;
import com.library.repository.LoanRepository;
import com.library.repository.MemberRepository;
import com.library.repository.TransactionManager;
import com.library.security.Authorizer;
import com.library.service.LoanService;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;

/**
 * Ödünç verme, iade ve uzatma iş kuralları.
 *
 * <p><b>Tutarlılık:</b> Ödünç ve iade işlemlerinde nüsha durumu ({@link BookCopy}) ile ödünç kaydı
 * ({@link Loan}) <b>aynı transaction</b> içinde değişir. Nüsha, {@code SELECT ... FOR UPDATE} ile
 * kilitlenir; aynı nüshaya gelen eşzamanlı istekler sırayla işlenir, ikincisi güncel durumu görüp
 * iş kuralı hatasıyla reddedilir.</p>
 *
 * <p><b>Yetki:</b> Tüm işlemler personel (ADMIN/LIBRARIAN) gerektirir; işlemi yapan kişi
 * ({@code processedBy}) çağıranın verdiği bir değer değil, oturumdaki kullanıcıdır.</p>
 *
 * <p><b>Zaman:</b> "Bugün" bilgisi {@link Clock} üzerinden alınır; böylece testlerde sabit saat
 * verilebilir.</p>
 */
public final class LoanServiceImpl implements LoanService {

    private static final String LOAN_LABEL = "Ödünç kaydı";
    private static final String MEMBER_LABEL = "Üye";
    private static final String COPY_LABEL = "Nüsha";

    private final LoanRepository loanRepository;
    private final MemberRepository memberRepository;
    private final BookCopyRepository bookCopyRepository;
    private final TransactionManager transactionManager;
    private final Clock clock;
    private final Authorizer authorizer;

    public LoanServiceImpl(LoanRepository loanRepository,
                           MemberRepository memberRepository,
                           BookCopyRepository bookCopyRepository,
                           TransactionManager transactionManager,
                           Clock clock,
                           Authorizer authorizer) {
        this.loanRepository = Objects.requireNonNull(loanRepository, "loanRepository");
        this.memberRepository = Objects.requireNonNull(memberRepository, "memberRepository");
        this.bookCopyRepository = Objects.requireNonNull(bookCopyRepository, "bookCopyRepository");
        this.transactionManager = Objects.requireNonNull(transactionManager, "transactionManager");
        this.clock = Objects.requireNonNull(clock, "clock");
        this.authorizer = Objects.requireNonNull(authorizer, "authorizer");
    }

    /**
     * {@inheritDoc}
     *
     * <p>{@code loanDate} boş verilirse bugünün tarihi (servis saatine göre) kullanılır.</p>
     */
    @Override
    public Loan borrowCopy(Long memberId, Long copyId, LocalDate loanDate, LocalDate dueDate) {
        Long processedBy = authorizer.requireStaff().id();
        LocalDate effectiveLoanDate = loanDate != null ? loanDate : today();
        Loan draft = new Loan(memberId, copyId, processedBy, effectiveLoanDate, dueDate);

        return transactionManager.inTransaction(() -> {
            Member member = memberRepository.findById(draft.getMemberId())
                    .orElseThrow(() -> new NotFoundException(MEMBER_LABEL, draft.getMemberId()));
            if (!member.isActive()) {
                throw new BusinessRuleException("Pasif üye ödünç alamaz: #" + member.getId());
            }

            BookCopy copy = lockCopy(draft.getCopyId());
            if (loanRepository.findActiveByCopyId(draft.getCopyId()).isPresent()) {
                throw new BusinessRuleException("Bu nüsha şu anda aktif ödünçte: #" + draft.getCopyId());
            }
            copy.markLoaned();
            bookCopyRepository.save(copy);
            return loanRepository.save(draft);
        });
    }

    /**
     * {@inheritDoc}
     *
     * <p>{@code returnDate} boş verilirse bugünün tarihi (servis saatine göre) kullanılır.</p>
     */
    @Override
    public Loan returnLoan(Long loanId, LocalDate returnDate) {
        authorizer.requireStaff();
        Objects.requireNonNull(loanId, "loanId");
        LocalDate effectiveReturnDate = returnDate != null ? returnDate : today();

        return transactionManager.inTransaction(() -> {
            Loan loan = loanRepository.findById(loanId)
                    .orElseThrow(() -> new NotFoundException(LOAN_LABEL, loanId));
            BookCopy copy = lockCopy(loan.getCopyId());
            loan.markReturned(effectiveReturnDate);
            copy.markReturned();
            bookCopyRepository.save(copy);
            return loanRepository.save(loan);
        });
    }

    @Override
    public Loan renewLoan(Long loanId, LocalDate newDueDate) {
        authorizer.requireStaff();
        Objects.requireNonNull(loanId, "loanId");
        Objects.requireNonNull(newDueDate, "newDueDate");

        return transactionManager.inTransaction(() -> {
            Loan loan = loanRepository.findById(loanId)
                    .orElseThrow(() -> new NotFoundException(LOAN_LABEL, loanId));
            if (loan.getStatus() == LoanStatus.RETURNED || loan.getReturnDate() != null) {
                throw new BusinessRuleException("İade edilmiş ödünç kaydının süresi uzatılamaz.");
            }
            if (loan.getRenewCount() >= Loan.MAX_RENEW_COUNT) {
                throw new BusinessRuleException(
                        "Maksimum uzatma sınırına (" + Loan.MAX_RENEW_COUNT + ") ulaşıldı.");
            }
            if (newDueDate.isBefore(loan.getDueDate())) {
                throw new ValidationException("Yeni son teslim tarihi",
                        "Yeni son teslim tarihi mevcut son teslim tarihinden önce olamaz.");
            }
            loan.setRenewCount(loan.getRenewCount() + 1);
            loan.setDueDate(newDueDate);
            return loanRepository.save(loan);
        });
    }

    @Override
    public Loan getById(Long loanId) {
        authorizer.requireStaff();
        Objects.requireNonNull(loanId, "loanId");
        return loanRepository.findById(loanId)
                .orElseThrow(() -> new NotFoundException(LOAN_LABEL, loanId));
    }

    @Override
    public List<Loan> listByMemberId(Long memberId) {
        authorizer.requireStaff();
        Objects.requireNonNull(memberId, "memberId");
        return loanRepository.findByMemberId(memberId);
    }

    @Override
    public List<Loan> listByStatus(LoanStatus status) {
        authorizer.requireStaff();
        Objects.requireNonNull(status, "status");
        return loanRepository.findByStatus(status);
    }

    @Override
    public List<Loan> listOverdue(LocalDate asOfDate) {
        authorizer.requireStaff();
        Objects.requireNonNull(asOfDate, "asOfDate");
        return loanRepository.findOverdue(asOfDate);
    }

    /** Nüshayı satır kilidiyle okur; yalnızca açık transaction içinde çağrılmalıdır. */
    private BookCopy lockCopy(Long copyId) {
        return bookCopyRepository.findByIdForUpdate(copyId)
                .orElseThrow(() -> new NotFoundException(COPY_LABEL, copyId));
    }

    private LocalDate today() {
        return LocalDate.now(clock);
    }
}
