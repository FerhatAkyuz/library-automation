package com.library.ui;

import java.util.Arrays;
import java.util.List;
import java.util.TreeSet;

/**
 * Katalog tablosunu kategoriye göre süzer. Saf mantıktır (JavaFX'e bağlı değil), bu yüzden test edilebilir.
 */
final class CategoryFilter {

    /** Süzgeç kapalıyken seçeneğin görünen adı. */
    static final String ALL = "Tüm kategoriler";

    private CategoryFilter() {
    }

    /**
     * @param row      tablo satırı
     * @param category seçilen kategori; {@code null} veya {@link #ALL} ise her satır uyar
     * @return satır seçilen kategoride ise {@code true}
     */
    static boolean matches(BookRow row, String category) {
        if (category == null || ALL.equals(category)) {
            return true;
        }
        return Arrays.stream(row.categories().split(","))
                .map(String::strip)
                .anyMatch(category::equals);
    }

    /**
     * @param rows tüm satırlar
     * @return {@link #ALL} ile başlayan, alfabetik (Türkçe karşılaştırmasız, sabit) kategori listesi
     */
    static List<String> options(List<BookRow> rows) {
        TreeSet<String> names = new TreeSet<>();
        for (BookRow row : rows) {
            if (row.categories() == null || row.categories().isBlank()) {
                continue;
            }
            Arrays.stream(row.categories().split(",")).map(String::strip).filter(s -> !s.isEmpty()).forEach(names::add);
        }
        java.util.ArrayList<String> result = new java.util.ArrayList<>();
        result.add(ALL);
        result.addAll(names);
        return result;
    }
}
