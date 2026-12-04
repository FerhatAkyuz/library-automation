package com.library.ui;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class MonthlyLoanCountsTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 3, 15);

    @Test
    void countsPerMonthIncludingEmptyOnesAcrossYearBoundary() {
        List<LocalDate> dates = List.of(
                LocalDate.of(2026, 3, 1), LocalDate.of(2026, 3, 10),
                LocalDate.of(2025, 12, 5), LocalDate.of(2024, 1, 1));

        List<MonthlyLoanCounts.Entry> result = MonthlyLoanCounts.lastMonths(dates, 4, TODAY);

        assertThat(result).extracting(MonthlyLoanCounts.Entry::month)
                .containsExactly(YearMonth.of(2025, 12), YearMonth.of(2026, 1),
                        YearMonth.of(2026, 2), YearMonth.of(2026, 3));
        assertThat(result).extracting(MonthlyLoanCounts.Entry::count).containsExactly(1, 0, 0, 2);
    }

    @Test
    void topRanksByCountThenName() {
        List<String> names = List.of("Zeynep", "Ali", "Ali", "Can", "Zeynep", "Deniz");

        List<MonthlyLoanCounts.Ranked> top = MonthlyLoanCounts.top(names, name -> name, 3);

        assertThat(top).extracting(MonthlyLoanCounts.Ranked::key).containsExactly("Ali", "Zeynep", "Can");
        assertThat(top.get(0).count()).isEqualTo(2);
    }

    @Test
    void ignoresBlankKeysAndNullDates() {
        assertThat(MonthlyLoanCounts.top(List.of("", " "), s -> s, 5)).isEmpty();
        assertThat(MonthlyLoanCounts.lastMonths(java.util.Arrays.asList((LocalDate) null), 2, TODAY))
                .extracting(MonthlyLoanCounts.Entry::count).containsExactly(0, 0);
    }
}
