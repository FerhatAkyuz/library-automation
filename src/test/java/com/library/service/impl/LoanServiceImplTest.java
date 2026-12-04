package com.library.service.impl;

import com.library.domain.enums.CopyStatus;
import com.library.domain.enums.LoanStatus;
import com.library.domain.enums.MembershipType;
import com.library.domain.enums.Role;
import com.library.domain.exception.AuthenticationException;
import com.library.domain.exception.AuthorizationException;
import com.library.domain.exception.BusinessRuleException;
import com.library.domain.exception.NotFoundException;
import com.library.domain.model.BookCopy;
import com.library.domain.model.Loan;
import com.library.domain.model.Member;
import com.library.repository.BookCopyRepository;
import com.library.repository.LoanRepository;
import com.library.repository.MemberRepository;
import com.library.repository.TransactionManager;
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
import java.util.Optional;
import java.util.function.Supplier;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class LoanServiceImplTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 12, 4);

    @Mock
    private LoanRepository loanRepository;

    @Mock
    private MemberRepository memberRepository;

    @Mock
    private BookCopyRepository bookCopyRepository;

    @Mock
    private TransactionManager transactionManager;

    private final SessionContext session = new SessionContext();

    private LoanServiceImpl service;

    @BeforeEach
    void setUp() {
        lenient().when(transactionManager.inTransaction(any())).thenAnswer(inv -> {
            Supplier<?> work = inv.getArgument(0);
            return work.get();
        });
        Clock clock = Clock.fixed(Instant.parse("2026-12-04T09:00:00Z"), ZoneOffset.UTC);
        service = new LoanServiceImpl(loanRepository, memberRepository, bookCopyRepository,
                transactionManager, clock, new Authorizer(session));
        session.start(new AuthenticatedUser(5L, "gorevli", "Görevli", Role.LIBRARIAN));
    }

    private Member activeMember(long id) {
        Member member = new Member("M-" + id, "Üye " + id, null, MembershipType.STANDARD);
        member.setId(id);
        member.setActive(true);
        return member;
    }

    private BookCopy copy(long id, CopyStatus status) {
        BookCopy copy = new BookCopy(1L, "BC-" + id);
        copy.setId(id);
        copy.setStatus(status);
        return copy;
    }

    @Test
    void borrowCopy_activeMemberAndAvailableCopy_createsActiveLoanAndMarksCopyLoaned() {
        BookCopy copy = copy(10L, CopyStatus.AVAILABLE);
        LocalDate dueDate = LocalDate.of(2026, 12, 18);

        when(memberRepository.findById(1L)).thenReturn(Optional.of(activeMember(1L)));
        when(bookCopyRepository.findByIdForUpdate(10L)).thenReturn(Optional.of(copy));
        when(loanRepository.findActiveByCopyId(10L)).thenReturn(Optional.empty());
        when(bookCopyRepository.save(any(BookCopy.class))).thenAnswer(inv -> inv.getArgument(0));
        when(loanRepository.save(any(Loan.class))).thenAnswer(inv -> inv.getArgument(0));

        Loan loan = service.borrowCopy(1L, 10L, TODAY, dueDate);

        assertThat(loan.getMemberId()).isEqualTo(1L);
        assertThat(loan.getCopyId()).isEqualTo(10L);
        assertThat(loan.getStatus()).isEqualTo(LoanStatus.ACTIVE);
        assertThat(loan.getDueDate()).isEqualTo(dueDate);
        assertThat(copy.getStatus()).isEqualTo(CopyStatus.LOANED);
        assertThat(loan.getProcessedBy()).isEqualTo(5L);
        verify(bookCopyRepository).save(copy);
    }

    @Test
    void borrowCopy_asMember_isForbiddenAndTouchesNothing() {
        session.start(new AuthenticatedUser(9L, "uye", "Üye", Role.MEMBER));

        assertThatThrownBy(() -> service.borrowCopy(1L, 10L, TODAY, TODAY.plusDays(14)))
                .isInstanceOf(AuthorizationException.class);
        verify(memberRepository, never()).findById(any());
        verify(loanRepository, never()).save(any());
    }

    @Test
    void borrowCopy_withoutSession_throwsAuthenticationException() {
        session.clear();

        assertThatThrownBy(() -> service.borrowCopy(1L, 10L, TODAY, TODAY.plusDays(14)))
                .isInstanceOf(AuthenticationException.class);
    }

    @Test
    void returnRenewAndRead_asMember_areForbidden() {
        session.start(new AuthenticatedUser(9L, "uye", "Üye", Role.MEMBER));

        assertThatThrownBy(() -> service.returnLoan(1L, TODAY)).isInstanceOf(AuthorizationException.class);
        assertThatThrownBy(() -> service.renewLoan(1L, TODAY)).isInstanceOf(AuthorizationException.class);
        assertThatThrownBy(() -> service.getById(1L)).isInstanceOf(AuthorizationException.class);
        assertThatThrownBy(() -> service.listOverdue(TODAY)).isInstanceOf(AuthorizationException.class);
    }

    @Test
    void borrowCopy_nullLoanDate_usesClockToday() {
        when(memberRepository.findById(1L)).thenReturn(Optional.of(activeMember(1L)));
        when(bookCopyRepository.findByIdForUpdate(10L)).thenReturn(Optional.of(copy(10L, CopyStatus.AVAILABLE)));
        when(loanRepository.findActiveByCopyId(10L)).thenReturn(Optional.empty());
        when(bookCopyRepository.save(any(BookCopy.class))).thenAnswer(inv -> inv.getArgument(0));
        when(loanRepository.save(any(Loan.class))).thenAnswer(inv -> inv.getArgument(0));

        Loan loan = service.borrowCopy(1L, 10L, null, TODAY.plusDays(14));

        assertThat(loan.getLoanDate()).isEqualTo(TODAY);
    }

    @Test
    void borrowCopy_inactiveMember_throwsBusinessRuleExceptionAndTouchesNothing() {
        Member member = activeMember(1L);
        member.setActive(false);
        when(memberRepository.findById(1L)).thenReturn(Optional.of(member));

        assertThatThrownBy(() -> service.borrowCopy(1L, 10L, TODAY, TODAY.plusDays(14)))
                .isInstanceOf(BusinessRuleException.class);
        verify(bookCopyRepository, never()).findByIdForUpdate(any());
        verify(loanRepository, never()).save(any());
    }

    @Test
    void borrowCopy_unknownCopy_throwsNotFoundException() {
        when(memberRepository.findById(1L)).thenReturn(Optional.of(activeMember(1L)));
        when(bookCopyRepository.findByIdForUpdate(10L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.borrowCopy(1L, 10L, TODAY, TODAY.plusDays(14)))
                .isInstanceOf(NotFoundException.class);
        verify(loanRepository, never()).save(any());
    }

    @Test
    void borrowCopy_alreadyActiveCopy_throwsBusinessRuleException() {
        when(memberRepository.findById(1L)).thenReturn(Optional.of(activeMember(1L)));
        when(bookCopyRepository.findByIdForUpdate(10L)).thenReturn(Optional.of(copy(10L, CopyStatus.AVAILABLE)));
        when(loanRepository.findActiveByCopyId(10L)).thenReturn(Optional.of(new Loan()));

        assertThatThrownBy(() -> service.borrowCopy(1L, 10L, TODAY, TODAY.plusDays(14)))
                .isInstanceOf(BusinessRuleException.class);
        verify(loanRepository, never()).save(any());
    }

    @Test
    void borrowCopy_copyNotAvailable_throwsBusinessRuleExceptionAndSavesNothing() {
        BookCopy lost = copy(10L, CopyStatus.LOST);
        when(memberRepository.findById(1L)).thenReturn(Optional.of(activeMember(1L)));
        when(bookCopyRepository.findByIdForUpdate(10L)).thenReturn(Optional.of(lost));
        when(loanRepository.findActiveByCopyId(10L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.borrowCopy(1L, 10L, TODAY, TODAY.plusDays(14)))
                .isInstanceOf(BusinessRuleException.class);
        verify(bookCopyRepository, never()).save(any());
        verify(loanRepository, never()).save(any());
    }

    @Test
    void returnLoan_marksLoanReturnedAndCopyAvailable() {
        Loan loan = new Loan(1L, 10L, 5L, LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 15));
        loan.setId(50L);
        BookCopy copy = copy(10L, CopyStatus.LOANED);

        when(loanRepository.findById(50L)).thenReturn(Optional.of(loan));
        when(bookCopyRepository.findByIdForUpdate(10L)).thenReturn(Optional.of(copy));
        when(bookCopyRepository.save(any(BookCopy.class))).thenAnswer(inv -> inv.getArgument(0));
        when(loanRepository.save(any(Loan.class))).thenAnswer(inv -> inv.getArgument(0));

        Loan returned = service.returnLoan(50L, LocalDate.of(2026, 12, 3));

        assertThat(returned.getStatus()).isEqualTo(LoanStatus.RETURNED);
        assertThat(returned.getReturnDate()).isEqualTo(LocalDate.of(2026, 12, 3));
        assertThat(copy.getStatus()).isEqualTo(CopyStatus.AVAILABLE);
        verify(bookCopyRepository).save(copy);
    }

    @Test
    void returnLoan_nullReturnDate_usesClockToday() {
        Loan loan = new Loan(1L, 10L, 5L, LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 15));
        loan.setId(50L);
        when(loanRepository.findById(50L)).thenReturn(Optional.of(loan));
        when(bookCopyRepository.findByIdForUpdate(10L)).thenReturn(Optional.of(copy(10L, CopyStatus.LOANED)));
        when(bookCopyRepository.save(any(BookCopy.class))).thenAnswer(inv -> inv.getArgument(0));
        when(loanRepository.save(any(Loan.class))).thenAnswer(inv -> inv.getArgument(0));

        Loan returned = service.returnLoan(50L, null);

        assertThat(returned.getReturnDate()).isEqualTo(TODAY);
    }

    @Test
    void returnLoan_alreadyReturned_throwsBusinessRuleExceptionAndSavesNothing() {
        Loan loan = new Loan(1L, 10L, 5L, LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 15));
        loan.setId(50L);
        loan.markReturned(LocalDate.of(2026, 12, 2));
        when(loanRepository.findById(50L)).thenReturn(Optional.of(loan));
        when(bookCopyRepository.findByIdForUpdate(10L)).thenReturn(Optional.of(copy(10L, CopyStatus.AVAILABLE)));

        assertThatThrownBy(() -> service.returnLoan(50L, TODAY))
                .isInstanceOf(BusinessRuleException.class);
        verify(bookCopyRepository, never()).save(any());
        verify(loanRepository, never()).save(any());
    }

    @Test
    void renewLoan_incrementsRenewCountUpToMaxAndRejectsBeyondLimit() {
        Loan loan = new Loan(1L, 10L, 5L, LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 10));
        loan.setId(50L);
        loan.setRenewCount(Loan.MAX_RENEW_COUNT);

        when(loanRepository.findById(50L)).thenReturn(Optional.of(loan));

        assertThatThrownBy(() -> service.renewLoan(50L, LocalDate.of(2026, 12, 20)))
                .isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void returnLoan_missingLoan_throwsNotFoundException() {
        when(loanRepository.findById(404L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.returnLoan(404L, TODAY))
                .isInstanceOf(NotFoundException.class);
    }
}
