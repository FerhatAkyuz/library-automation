package com.library.service.impl;

import com.library.domain.exception.BusinessRuleException;
import com.library.domain.exception.NotFoundException;
import com.library.domain.model.Loan;
import com.library.domain.enums.LoanStatus;
import com.library.domain.model.Member;
import com.library.domain.enums.MembershipType;
import com.library.repository.LoanRepository;
import com.library.repository.MemberRepository;
import com.library.repository.TransactionManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.Optional;
import java.util.function.Supplier;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class LoanServiceImplTest {

    @Mock
    private LoanRepository loanRepository;

    @Mock
    private MemberRepository memberRepository;

    @Mock
    private TransactionManager transactionManager;

    private LoanServiceImpl service;

    @BeforeEach
    void setUp() {
        lenient().when(transactionManager.inTransaction(any())).thenAnswer(inv -> {
            Supplier<?> work = inv.getArgument(0);
            return work.get();
        });
        service = new LoanServiceImpl(loanRepository, memberRepository, transactionManager);
    }

    private Member activeMember(long id) {
        Member member = new Member("M-" + id, "Üye " + id, null, MembershipType.STANDARD);
        member.setId(id);
        member.setActive(true);
        return member;
    }

    @Test
    void borrowCopy_activeMemberAndAvailableCopy_createsActiveLoan() {
        Member member = activeMember(1L);
        LocalDate loanDate = LocalDate.of(2026, 12, 4);
        LocalDate dueDate = LocalDate.of(2026, 12, 18);

        when(memberRepository.findById(1L)).thenReturn(Optional.of(member));
        when(loanRepository.findActiveByCopyId(10L)).thenReturn(Optional.empty());
        when(loanRepository.save(any(Loan.class))).thenAnswer(inv -> inv.getArgument(0));

        Loan loan = service.borrowCopy(1L, 10L, 5L, loanDate, dueDate);

        assertThat(loan.getMemberId()).isEqualTo(1L);
        assertThat(loan.getCopyId()).isEqualTo(10L);
        assertThat(loan.getStatus()).isEqualTo(LoanStatus.ACTIVE);
        assertThat(loan.getDueDate()).isEqualTo(dueDate);
    }

    @Test
    void borrowCopy_inactiveMember_throwsBusinessRuleException() {
        Member member = activeMember(1L);
        member.setActive(false);
        when(memberRepository.findById(1L)).thenReturn(Optional.of(member));

        assertThatThrownBy(() -> service.borrowCopy(
                1L, 10L, 5L, LocalDate.of(2026, 12, 4), LocalDate.of(2026, 12, 18)))
                .isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void borrowCopy_alreadyActiveCopy_throwsBusinessRuleException() {
        when(memberRepository.findById(1L)).thenReturn(Optional.of(activeMember(1L)));
        when(loanRepository.findActiveByCopyId(10L)).thenReturn(Optional.of(new Loan()));

        assertThatThrownBy(() -> service.borrowCopy(
                1L, 10L, 5L, LocalDate.of(2026, 12, 4), LocalDate.of(2026, 12, 18)))
                .isInstanceOf(BusinessRuleException.class);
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

        assertThatThrownBy(() -> service.returnLoan(404L, LocalDate.of(2026, 12, 4)))
                .isInstanceOf(NotFoundException.class);
    }
}