package com.library.domain.model;

import com.library.domain.enums.LoanStatus;

import com.library.domain.exception.BusinessRuleException;
import com.library.domain.exception.ValidationException;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class LoanTest {

    @Test
    void validLoan_initializesActiveStatusAndZeroRenewals() {
        LocalDate loanDate = LocalDate.of(2026, 12, 1);
        LocalDate dueDate = LocalDate.of(2026, 12, 15);

        Loan loan = new Loan(1L, 10L, 2L, loanDate, dueDate);

        assertThat(loan.isNew()).isTrue();
        assertThat(loan.getMemberId()).isEqualTo(1L);
        assertThat(loan.getCopyId()).isEqualTo(10L);
        assertThat(loan.getProcessedBy()).isEqualTo(2L);
        assertThat(loan.getLoanDate()).isEqualTo(loanDate);
        assertThat(loan.getDueDate()).isEqualTo(dueDate);
        assertThat(loan.getReturnDate()).isNull();
        assertThat(loan.getRenewCount()).isZero();
        assertThat(loan.getStatus()).isEqualTo(LoanStatus.ACTIVE);
    }

    @Test
    void dueDateBeforeLoanDate_throwsValidationException() {
        LocalDate loanDate = LocalDate.of(2026, 12, 10);
        LocalDate invalidDueDate = LocalDate.of(2026, 12, 5);

        assertThatThrownBy(() -> new Loan(1L, 10L, 2L, loanDate, invalidDueDate))
                .isInstanceOf(ValidationException.class);
    }

    @Test
    void renewCount_enforcesMaxLimit() {
        Loan loan = new Loan(1L, 10L, 2L, LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 15));

        loan.setRenewCount(Loan.MAX_RENEW_COUNT);
        assertThat(loan.getRenewCount()).isEqualTo(2);

        assertThatThrownBy(() -> loan.setRenewCount(Loan.MAX_RENEW_COUNT + 1))
                .isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> loan.setRenewCount(-1))
                .isInstanceOf(ValidationException.class);
    }

    @Test
    void markReturned_updatesStatusAndPreventsDoubleReturn() {
        LocalDate loanDate = LocalDate.of(2026, 12, 1);
        LocalDate returnDate = LocalDate.of(2026, 12, 10);
        Loan loan = new Loan(1L, 10L, 2L, loanDate, LocalDate.of(2026, 12, 15));

        loan.markReturned(returnDate);

        assertThat(loan.getReturnDate()).isEqualTo(returnDate);
        assertThat(loan.getStatus()).isEqualTo(LoanStatus.RETURNED);
        assertThatThrownBy(() -> loan.markReturned(returnDate))
                .isInstanceOf(BusinessRuleException.class);
    }
}