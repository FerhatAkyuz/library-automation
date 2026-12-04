package com.library.service.impl;

import com.library.domain.exception.BusinessRuleException;
import com.library.domain.exception.NotFoundException;
import com.library.domain.exception.ValidationException;
import com.library.domain.model.Loan;
import com.library.domain.model.LoanStatus;
import com.library.domain.model.Member;
import com.library.repository.LoanRepository;
import com.library.repository.MemberRepository;
import com.library.repository.TransactionManager;
import com.library.service.LoanService;

import java.time.LocalDate;
import java.util.List;
import java.util.Objects;

public final class LoanServiceImpl implements LoanService {

    private static final String LOAN_LABEL = "Ödünç kaydı";
    private static final String MEMBER_LABEL = "Üye";

    private final LoanRepository loanRepository;
    private final MemberRepository memberRepository;
    private final TransactionManager transactionManager;

    public LoanServiceImpl(LoanRepository loanRepository,
                           MemberRepository memberRepository,
                           TransactionManager transactionManager) {
        this.loanRepository = Objects.requireNonNull(loanRepository, "loanRepository");
        this.memberRepository = Objects.requireNonNull(memberRepository, "memberRepository");
        this.transactionManager = Objects.requireNonNull(transactionManager, "transactionManager");
    }

    @Override
    public Loan borrowCopy(Long memberId, Long copyId, Long processedBy, LocalDate loanDate, LocalDate dueDate) {
        Loan draft = new Loan(memberId, copyId, processedBy, loanDate, dueDate);

        return transactionManager.inTransaction(() -> {
            Member member = memberRepository.findById(draft.getMemberId())
                    .orElseThrow(() -> new NotFoundException(MEMBER_LABEL, draft.getMemberId()));
            if (!member.isActive()) {
                throw new BusinessRuleException("Pasif üye ödünç alamaz: #" + member.getId());
            }
            if (loanRepository.findActiveByCopyId(draft.getCopyId()).isPresent()) {
                throw new BusinessRuleException("Bu nüsha şu anda aktif ödünçte: #" + draft.getCopyId());
            }
            return loanRepository.save(draft);
        });
    }

    @Override
    public Loan returnLoan(Long loanId, LocalDate returnDate) {
        Objects.requireNonNull(loanId, "loanId");
        Objects.requireNonNull(returnDate, "returnDate");

        return transactionManager.inTransaction(() -> {
            Loan loan = loanRepository.findById(loanId)
                    .orElseThrow(() -> new NotFoundException(LOAN_LABEL, loanId));
            loan.markReturned(returnDate);
            return loanRepository.save(loan);
        });
    }

    @Override
    public Loan renewLoan(Long loanId, LocalDate newDueDate) {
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
        Objects.requireNonNull(loanId, "loanId");
        return loanRepository.findById(loanId)
                .orElseThrow(() -> new NotFoundException(LOAN_LABEL, loanId));
    }

    @Override
    public List<Loan> listByMemberId(Long memberId) {
        Objects.requireNonNull(memberId, "memberId");
        return loanRepository.findByMemberId(memberId);
    }

    @Override
    public List<Loan> listByStatus(LoanStatus status) {
        Objects.requireNonNull(status, "status");
        return loanRepository.findByStatus(status);
    }

    @Override
    public List<Loan> listOverdue(LocalDate asOfDate) {
        Objects.requireNonNull(asOfDate, "asOfDate");
        return loanRepository.findOverdue(asOfDate);
    }
}