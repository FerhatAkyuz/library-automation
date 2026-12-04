package com.library.ui;

import com.library.domain.model.Book;
import com.library.domain.model.Category;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class CategoryDistributionTest {

    private static Book book(String title, String... categories) {
        Book book = new Book(null, title);
        book.setCategories(java.util.Arrays.stream(categories).map(Category::new).toList());
        return book;
    }

    @Test
    void top_ordersByCountThenName_andLimits() {
        List<Book> books = List.of(
                book("A", "Tarih"), book("B", "Tarih", "Felsefe"), book("C", "Felsefe"),
                book("D", "Şiir"), book("E", "Tarih"));

        List<CategoryDistribution.Entry> top = CategoryDistribution.top(books, 2);

        assertThat(top).containsExactly(
                new CategoryDistribution.Entry("Tarih", 3),
                new CategoryDistribution.Entry("Felsefe", 2));
    }

    @Test
    void top_emptyInputGivesEmptyList() {
        assertThat(CategoryDistribution.top(List.of(), 5)).isEmpty();
    }
}
