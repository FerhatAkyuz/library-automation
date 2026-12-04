package com.library.service.impl;

import com.library.domain.enums.CopyStatus;
import com.library.domain.enums.LoanStatus;
import com.library.dto.DashboardStats;
import com.library.repository.BookCopyRepository;
import com.library.repository.BookRepository;
import com.library.repository.LoanRepository;
import com.library.repository.MemberRepository;
import com.library.security.Authorizer;
import com.library.service.DashboardService;

import java.time.Clock;
import java.time.LocalDate;
import java.util.Objects;

/**
 * {@link DashboardService} uygulaması.
 *
 * <p><b>Not:</b> Ödünç sayıları şimdilik kayıtlar listelenip sayılarak bulunur. Ödünç sayısı
 * büyüdüğünde tek bir {@code COUNT} sorgusuna geçilmelidir.</p>
 */
public final class DashboardServiceImpl implements DashboardService {

    private final BookRepository bookRepository;
    private final BookCopyRepository bookCopyRepository;
    private final MemberRepository memberRepository;
    private final LoanRepository loanRepository;
    private final Authorizer authorizer;
    private final Clock clock;

    public DashboardServiceImpl(BookRepository bookRepository,
                                BookCopyRepository bookCopyRepository,
                                MemberRepository memberRepository,
                                LoanRepository loanRepository,
                                Authorizer authorizer,
                                Clock clock) {
        this.bookRepository = Objects.requireNonNull(bookRepository, "bookRepository");
        this.bookCopyRepository = Objects.requireNonNull(bookCopyRepository, "bookCopyRepository");
        this.memberRepository = Objects.requireNonNull(memberRepository, "memberRepository");
        this.loanRepository = Objects.requireNonNull(loanRepository, "loanRepository");
        this.authorizer = Objects.requireNonNull(authorizer, "authorizer");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    @Override
    public DashboardStats getStats() {
        authorizer.requireStaff();
        LocalDate today = LocalDate.now(clock);
        return new DashboardStats(
                bookRepository.count(),
                bookCopyRepository.count(),
                bookCopyRepository.countByStatus(CopyStatus.AVAILABLE),
                memberRepository.count(),
                loanRepository.findByStatus(LoanStatus.ACTIVE).size(),
                loanRepository.findOverdue(today).size());
    }
}
