package com.library.ui;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class BookSearchTest {

    private static final BookRow ROW =
            new BookRow(1L, "9780000000012", "Suç ve Ceza", "Fyodor Dostoyevski", "Rus Edebiyatı", "", "", 0, 0);

    @Test
    void blankMatchesEverything() {
        assertThat(BookSearch.matches(ROW, null)).isTrue();
        assertThat(BookSearch.matches(ROW, "  ")).isTrue();
    }

    @Test
    void matchesTitleAuthorAndIsbnIgnoringCase() {
        assertThat(BookSearch.matches(ROW, "SUÇ")).isTrue();
        assertThat(BookSearch.matches(ROW, "dostoyevski")).isTrue();
        assertThat(BookSearch.matches(ROW, "9780000")).isTrue();
    }

    @Test
    void handlesTurkishDottedAndDotlessI() {
        BookRow row = new BookRow(2L, "", "ISPARTA Yolları", "Işık İnci", "", "", "", 0, 0);

        assertThat(BookSearch.matches(row, "ısparta")).isTrue();
        assertThat(BookSearch.matches(row, "IŞIK")).isTrue();
        assertThat(BookSearch.matches(row, "inci")).isTrue();
        assertThat(BookSearch.matches(row, "ınci")).isFalse();
    }

    @Test
    void nonMatchingTextIsRejected() {
        assertThat(BookSearch.matches(ROW, "tolstoy")).isFalse();
    }
}
