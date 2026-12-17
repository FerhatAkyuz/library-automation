package com.library.ui;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class ColumnComparatorsTest {

    @Test
    void datesSortByCalendarNotByText() {
        List<String> dates = new ArrayList<>(List.of("02.03.2026", "15.01.2027", "28.12.2025", "", "01.03.2026"));

        dates.sort(ColumnComparators.date());

        assertThat(dates).containsExactly("", "28.12.2025", "01.03.2026", "02.03.2026", "15.01.2027");
    }

    @Test
    void moneySortsByAmountAndTreatsBlankAsZero() {
        List<String> amounts = new ArrayList<>(List.of("1.234,50 ₺", "24,00 ₺", "", "300,00 ₺"));

        amounts.sort(ColumnComparators.money());

        assertThat(amounts).containsExactly("", "24,00 ₺", "300,00 ₺", "1.234,50 ₺");
        assertThat(ColumnComparators.parseMoney("1.234,50 ₺")).isEqualByComparingTo("1234.50");
    }

    @Test
    void numbersSortNumerically() {
        List<String> values = new ArrayList<>(List.of("10", "2", "x", "1"));

        values.sort(ColumnComparators.number());

        assertThat(values).containsExactly("x", "1", "2", "10");
    }

    @Test
    void textUsesTurkishAlphabet() {
        List<String> words = new ArrayList<>(List.of("şule", "çınar", "can"));

        words.sort(ColumnComparators.text());

        assertThat(words).containsExactly("can", "çınar", "şule");
    }
}
