package com.library.ui;

import com.library.domain.model.Loan;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

class LoanRowTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 12, 4);

    private Loan loan(LocalDate loanDate, LocalDate dueDate) {
        Loan loan = new Loan(1L, 2L, 3L, loanDate, dueDate);
        loan.setId(10L);
        return loan;
    }

    @Test
    void from_notYetDue_isOnLoan() {
        LoanRow row = LoanRow.from(loan(LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 15)),
                "M-001 - Ali Veli", "BC-1", "Temiz Kod", TODAY);

        assertThat(row.statusText()).isEqualTo("Ödünçte");
        assertThat(row.returned()).isFalse();
        assertThat(row.loanDate()).isEqualTo("01.12.2026");
        assertThat(row.dueDate()).isEqualTo("15.12.2026");
        assertThat(row.returnDate()).isEmpty();
        assertThat(row.dueDateValue()).isEqualTo(LocalDate.of(2026, 12, 15));
    }

    @Test
    void from_dueToday_isStillOnLoan() {
        LoanRow row = LoanRow.from(loan(LocalDate.of(2026, 11, 20), TODAY), "M", "BC", "K", TODAY);

        assertThat(row.statusText()).isEqualTo("Ödünçte");
    }

    @Test
    void from_pastDueAndNotReturned_showsDaysLate() {
        LoanRow row = LoanRow.from(loan(LocalDate.of(2026, 11, 1), LocalDate.of(2026, 11, 29)),
                "M", "BC", "K", TODAY);

        assertThat(row.statusText()).isEqualTo("Gecikmiş (5 gün)");
        assertThat(row.returned()).isFalse();
    }

    @Test
    void from_returnedLoan_showsReturnDateAndIgnoresLateness() {
        Loan loan = loan(LocalDate.of(2026, 11, 1), LocalDate.of(2026, 11, 15));
        loan.markReturned(LocalDate.of(2026, 11, 20));

        LoanRow row = LoanRow.from(loan, "M", "BC", "K", TODAY);

        assertThat(row.statusText()).isEqualTo("İade edildi");
        assertThat(row.returned()).isTrue();
        assertThat(row.returnDate()).isEqualTo("20.11.2026");
    }
}
