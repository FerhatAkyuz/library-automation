package com.library.domain.model;

import com.library.domain.exception.ValidationException;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class BookTest {

    // ---------------------------------------------------------------- ISBN

    @Test
    void normalizeIsbn_removesHyphensAndSpaces() {
        assertThat(Book.normalizeIsbn("978-0-306-40615-7")).isEqualTo("9780306406157");
        assertThat(Book.normalizeIsbn(" 0-306-40615-2 ")).isEqualTo("0306406152");
    }

    @Test
    void normalizeIsbn_acceptsIsbn10WithLowercaseCheckX() {
        assertThat(Book.normalizeIsbn("0-8044-2957-x")).isEqualTo("080442957X");
    }

    @Test
    void normalizeIsbn_blankOrNull_returnsNull() {
        assertThat(Book.normalizeIsbn(null)).isNull();
        assertThat(Book.normalizeIsbn("   ")).isNull();
    }

    @Test
    void normalizeIsbn_rejectsWrongChecksumLengthAndLetters() {
        assertThatThrownBy(() -> Book.normalizeIsbn("9780306406158")).isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> Book.normalizeIsbn("12345")).isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> Book.normalizeIsbn("97803064061AB")).isInstanceOf(ValidationException.class);
    }

    @Test
    void setIsbn_storesNormalizedValue() {
        Book book = new Book("Başlık");
        book.setIsbn("978-0-13-468599-1");

        assertThat(book.getIsbn()).isEqualTo("9780134685991");
    }

    // ---------------------------------------------------------------- Alanlar

    @Test
    void title_isRequiredAndTrimmed() {
        assertThatThrownBy(() -> new Book("   ")).isInstanceOf(ValidationException.class);
        assertThat(new Book("  Suç ve Ceza  ").getTitle()).isEqualTo("Suç ve Ceza");
    }

    @Test
    void publishYear_mustBeInRange_orNull() {
        Book book = new Book("Başlık");

        book.setPublishYear(1000);
        book.setPublishYear(null);
        assertThatThrownBy(() -> book.setPublishYear(999)).isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> book.setPublishYear(2101)).isInstanceOf(ValidationException.class);
    }

    @Test
    void pageCount_mustBePositive_orNull() {
        Book book = new Book("Başlık");

        book.setPageCount(1);
        book.setPageCount(null);
        assertThatThrownBy(() -> book.setPageCount(0)).isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> book.setPageCount(-5)).isInstanceOf(ValidationException.class);
    }

    // ---------------------------------------------------------------- İlişkiler

    @Test
    void addAuthor_ignoresDuplicates_andRejectsNull() {
        Book book = new Book("Başlık");
        Author author = new Author("Yazar");

        book.addAuthor(author);
        book.addAuthor(author);

        assertThat(book.getAuthors()).containsExactly(author);
        assertThatThrownBy(() -> book.addAuthor(null)).isInstanceOf(NullPointerException.class);
    }

    @Test
    void getAuthors_isUnmodifiable() {
        Book book = new Book("Başlık");

        assertThatThrownBy(() -> book.getAuthors().add(new Author("Yazar")))
                .isInstanceOf(UnsupportedOperationException.class);
        assertThatThrownBy(() -> book.getCategories().add(new Category("Kategori")))
                .isInstanceOf(UnsupportedOperationException.class);
    }

    @Test
    void setAuthors_replacesAndDeduplicates_evenWhenGivenItsOwnView() {
        Book book = new Book("Başlık");
        Author first = new Author("Bir");
        Author second = new Author("İki");
        book.addAuthor(first);

        book.setAuthors(List.of(second, second));
        assertThat(book.getAuthors()).containsExactly(second);

        book.setAuthors(book.getAuthors());
        assertThat(book.getAuthors()).containsExactly(second);
    }

    @Test
    void removeAuthor_reportsWhetherSomethingWasRemoved() {
        Book book = new Book("Başlık");
        Author author = new Author("Yazar");
        book.addAuthor(author);

        assertThat(book.removeAuthor(author)).isTrue();
        assertThat(book.removeAuthor(author)).isFalse();
    }

    @Test
    void categories_behaveLikeAuthors() {
        Book book = new Book("Başlık");
        Category category = new Category("Roman");

        book.addCategory(category);
        book.addCategory(category);
        assertThat(book.getCategories()).containsExactly(category);

        book.setCategories(List.of());
        assertThat(book.getCategories()).isEmpty();
    }

    // ---------------------------------------------------------------- Kimlik

    @Test
    void equality_isBasedOnId_andUnsavedBooksAreNeverEqual() {
        Book first = new Book("Aynı");
        Book second = new Book("Aynı");
        assertThat(first).isNotEqualTo(second);

        first.setId(1L);
        second.setId(1L);
        assertThat(first).isEqualTo(second);
        assertThat(first.hashCode()).isEqualTo(second.hashCode());
    }
}
