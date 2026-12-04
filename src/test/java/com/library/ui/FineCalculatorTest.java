package com.library.ui;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

class FineCalculatorTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 12, 4);

    @Test
    void fine_isDaysLateTimesRate() {
        BigDecimal fine = FineCalculator.fine(TODAY.minusDays(12), TODAY, false, FineCalculator.DAILY_RATE);

        assertThat(fine).isEqualByComparingTo("24.00");
    }

    @Test
    void fine_isZeroWhenNotLateOrReturned() {
        assertThat(FineCalculator.fine(TODAY, TODAY, false, FineCalculator.DAILY_RATE)).isEqualByComparingTo("0");
        assertThat(FineCalculator.fine(TODAY.plusDays(3), TODAY, false, FineCalculator.DAILY_RATE)).isEqualByComparingTo("0");
        assertThat(FineCalculator.fine(TODAY.minusDays(9), TODAY, true, FineCalculator.DAILY_RATE)).isEqualByComparingTo("0");
    }

    @Test
    void format_usesTurkishDecimalCommaAndHidesZero() {
        assertThat(FineCalculator.format(new BigDecimal("24"))).isEqualTo("24,00 ₺");
        assertThat(FineCalculator.format(new BigDecimal("1234.5"))).isEqualTo("1.234,50 ₺");
        assertThat(FineCalculator.format(BigDecimal.ZERO)).isEmpty();
    }
}
