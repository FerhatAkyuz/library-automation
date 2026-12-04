package com.library.ui;

import com.library.domain.model.Author;
import com.library.domain.model.Book;
import com.library.domain.model.Category;
import com.library.domain.model.Publisher;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class BookRowTest {

    @Test
    void from_fullBook_flattensRelationsToText() {
        Book book = new Book("978-0-306-40615-7", "Temiz Kod");
        book.setId(4L);
        book.setPublisher(new Publisher("Kodlab"));
        book.setPublishYear(2008);
        book.addAuthor(new Author("Robert Martin"));
        book.addAuthor(new Author("Ikinci Yazar"));
        book.addCategory(new Category("Yazılım"));

        BookRow row = BookRow.from(book, 2, 3);

        assertThat(row.id()).isEqualTo(4L);
        assertThat(row.isbn()).isEqualTo("9780306406157");
        assertThat(row.authors()).isEqualTo("Robert Martin, Ikinci Yazar");
        assertThat(row.categories()).isEqualTo("Yazılım");
        assertThat(row.publisher()).isEqualTo("Kodlab");
        assertThat(row.publishYear()).isEqualTo("2008");
        assertThat(row.copiesText()).isEqualTo("2 / 3");
    }

    @Test
    void from_bookWithoutOptionalFields_usesEmptyText() {
        Book book = new Book("Sade Kitap");
        book.setId(1L);

        BookRow row = BookRow.from(book, 0, 0);

        assertThat(row.isbn()).isEmpty();
        assertThat(row.authors()).isEmpty();
        assertThat(row.publisher()).isEmpty();
        assertThat(row.publishYear()).isEmpty();
        assertThat(row.copiesText()).isEqualTo("0 / 0");
    }
}
