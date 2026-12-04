package com.library.ui;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class CategoryFilterTest {

    private static BookRow row(String categories) {
        return new BookRow(1L, "", "Başlık", "Yazar", categories, "", "", 0, 0);
    }

    @Test
    void matches_allOrNullAcceptsEverything() {
        assertThat(CategoryFilter.matches(row("Felsefe"), null)).isTrue();
        assertThat(CategoryFilter.matches(row(""), CategoryFilter.ALL)).isTrue();
    }

    @Test
    void matches_requiresExactCategoryName() {
        BookRow book = row("Rus Edebiyatı, Dünya Klasikleri");
        assertThat(CategoryFilter.matches(book, "Rus Edebiyatı")).isTrue();
        assertThat(CategoryFilter.matches(book, "Dünya Klasikleri")).isTrue();
        assertThat(CategoryFilter.matches(book, "Rus")).isFalse();
        assertThat(CategoryFilter.matches(book, "Tarih")).isFalse();
    }

    @Test
    void options_startsWithAllAndListsDistinctNames() {
        List<String> options = CategoryFilter.options(List.of(row("B, A"), row("A"), row("")));
        assertThat(options).containsExactly(CategoryFilter.ALL, "A", "B");
    }
}
