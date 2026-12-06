package com.library.ui;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Random;

import static org.assertj.core.api.Assertions.assertThat;

class BookRecommenderTest {

    private static final List<BookRecommender.Candidate> BOOKS = List.of(
            new BookRecommender.Candidate("Dune", "Frank Herbert", List.of("Bilim Kurgu ve Fantastik")),
            new BookRecommender.Candidate("Vakıf", "Isaac Asimov", List.of("Bilim Kurgu ve Fantastik")),
            new BookRecommender.Candidate("Suç ve Ceza", "Dostoyevski", List.of("Rus Edebiyatı", "Dünya Klasikleri")),
            new BookRecommender.Candidate("Hamlet", "Shakespeare", List.of("Şiir ve Tiyatro")));

    @Test
    void picksOnlyMatchingCategories() {
        List<BookRecommender.Candidate> result =
                BookRecommender.pick(BOOKS, List.of("bilim kurgu"), 5, new Random(1));

        assertThat(result).extracting(BookRecommender.Candidate::title).containsExactlyInAnyOrder("Dune", "Vakıf");
    }

    @Test
    void limitsCountAndAcceptsAnyKeyword() {
        assertThat(BookRecommender.pick(BOOKS, List.of("tiyatro", "rus edebiyatı"), 1, new Random(2))).hasSize(1);
        assertThat(BookRecommender.pick(BOOKS, List.of(), 3, new Random(3))).hasSize(3);
    }

    @Test
    void noMatchOrZeroCountGivesEmptyList() {
        assertThat(BookRecommender.pick(BOOKS, List.of("tarih"), 3, new Random(4))).isEmpty();
        assertThat(BookRecommender.pick(BOOKS, List.of(), 0, new Random(5))).isEmpty();
    }

    @Test
    void matchesTurkishCapitalLetters() {
        List<BookRecommender.Candidate> books = List.of(
                new BookRecommender.Candidate("X", "Y", List.of("ŞİİR VE TİYATRO")));

        assertThat(BookRecommender.pick(books, List.of("şiir"), 1, new Random(6))).hasSize(1);
    }

    @Test
    void searchFindsByTitleOrAuthorWithTitlePrefixFirst() {
        List<BookRecommender.Candidate> result = BookRecommender.search(BOOKS, "ce", 5);

        assertThat(result).extracting(BookRecommender.Candidate::title).containsExactly("Suç ve Ceza");
        assertThat(BookRecommender.search(BOOKS, "ASİMOV", 5)).extracting(BookRecommender.Candidate::title)
                .containsExactly("Vakıf");
        assertThat(BookRecommender.search(BOOKS, " ", 5)).isEmpty();
    }
}
