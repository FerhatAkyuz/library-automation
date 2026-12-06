package com.library.ui;

import com.library.domain.model.Loan;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class DueSoonTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 12, 7);

    private static Loan loan(LocalDate due) {
        return new Loan(1L, 1L, 1L, due.minusDays(14), due);
    }

    @Test
    void selectsOnlyLoansDueWithinWindowSortedByDate() {
        Loan today = loan(TODAY);
        Loan in2 = loan(TODAY.plusDays(2));
        Loan in3 = loan(TODAY.plusDays(3));
        Loan in4 = loan(TODAY.plusDays(4));
        Loan overdue = loan(TODAY.minusDays(1));

        List<Loan> result = DueSoon.within(List.of(in3, in4, overdue, in2, today), TODAY, 3);

        assertThat(result).containsExactly(today, in2, in3);
    }

    @Test
    void ignoresReturnedLoansAndNegativeWindow() {
        Loan returned = loan(TODAY.plusDays(1));
        returned.setReturnDate(TODAY);

        assertThat(DueSoon.within(List.of(returned), TODAY, 3)).isEmpty();
        assertThat(DueSoon.within(List.of(loan(TODAY)), TODAY, -1)).isEmpty();
    }

    @Test
    void remainingTextIsReadable() {
        assertThat(DueSoon.remainingText(TODAY, TODAY)).isEqualTo("Bugün");
        assertThat(DueSoon.remainingText(TODAY.plusDays(1), TODAY)).isEqualTo("Yarın");
        assertThat(DueSoon.remainingText(TODAY.plusDays(3), TODAY)).isEqualTo("3 gün");
    }
}
