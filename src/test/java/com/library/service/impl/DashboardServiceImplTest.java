package com.library.service.impl;

import com.library.domain.enums.CopyStatus;
import com.library.domain.enums.LoanStatus;
import com.library.domain.enums.Role;
import com.library.domain.exception.AuthorizationException;
import com.library.domain.model.Loan;
import com.library.dto.DashboardStats;
import com.library.repository.BookCopyRepository;
import com.library.repository.BookRepository;
import com.library.repository.LoanRepository;
import com.library.repository.MemberRepository;
import com.library.security.AuthenticatedUser;
import com.library.security.Authorizer;
import com.library.security.SessionContext;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DashboardServiceImplTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 12, 4);

    private final SessionContext session = new SessionContext();

    @Mock
    private BookRepository bookRepository;
    @Mock
    private BookCopyRepository bookCopyRepository;
    @Mock
    private MemberRepository memberRepository;
    @Mock
    private LoanRepository loanRepository;

    private DashboardServiceImpl service;

    @BeforeEach
    void setUp() {
        Clock clock = Clock.fixed(Instant.parse("2026-12-04T09:00:00Z"), ZoneOffset.UTC);
        service = new DashboardServiceImpl(bookRepository, bookCopyRepository, memberRepository,
                loanRepository, new Authorizer(session), clock);
    }

    private static Loan loan() {
        return new Loan(1L, 2L, 3L, LocalDate.of(2026, 11, 1), LocalDate.of(2026, 11, 15));
    }

    @Test
    void getStats_asStaff_collectsCountsFromRepositories() {
        session.start(new AuthenticatedUser(1L, "gorevli", "Görevli", Role.LIBRARIAN));
        when(bookRepository.count()).thenReturn(12L);
        when(bookCopyRepository.count()).thenReturn(30L);
        when(bookCopyRepository.countByStatus(CopyStatus.AVAILABLE)).thenReturn(25L);
        when(memberRepository.count()).thenReturn(8L);
        when(loanRepository.findByStatus(LoanStatus.ACTIVE)).thenReturn(List.of(loan(), loan(), loan()));
        when(loanRepository.findOverdue(TODAY)).thenReturn(List.of(loan()));

        DashboardStats stats = service.getStats();

        assertThat(stats).isEqualTo(new DashboardStats(12, 30, 25, 8, 3, 1));
    }

    @Test
    void getStats_asMember_isForbidden() {
        session.start(new AuthenticatedUser(2L, "uye", "Üye", Role.MEMBER));

        assertThatThrownBy(service::getStats).isInstanceOf(AuthorizationException.class);
    }
}
