package com.library.ui;

import com.library.domain.model.Book;
import com.library.domain.model.Category;

import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Kitapların kategorilere göre dağılımını hesaplar (ana sayfadaki çubuk grafik için).
 * Saf mantıktır; JavaFX'e bağlı değildir.
 */
final class CategoryDistribution {

    /** Bir kategorideki kitap sayısı. */
    record Entry(String name, long count) {
    }

    private CategoryDistribution() {
    }

    /**
     * @param books kitaplar (kategorileriyle yüklenmiş)
     * @param limit en fazla kaç kategori döndürüleceği
     * @return kitap sayısına göre azalan; eşitlikte ada göre sıralı kategoriler
     */
    static List<Entry> top(List<Book> books, int limit) {
        Map<String, Long> counts = books.stream()
                .flatMap(book -> book.getCategories().stream())
                .map(Category::getName)
                .collect(Collectors.groupingBy(name -> name, LinkedHashMap::new, Collectors.counting()));
        return counts.entrySet().stream()
                .map(entry -> new Entry(entry.getKey(), entry.getValue()))
                .sorted(Comparator.comparingLong(Entry::count).reversed().thenComparing(Entry::name))
                .limit(limit)
                .toList();
    }
}
