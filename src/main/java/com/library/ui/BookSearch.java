package com.library.ui;

import java.util.Locale;

/**
 * Katalogda anlık arama: yazılan metin başlıkta, yazarlarda veya ISBN'de (büyük/küçük harf ve
 * Türkçe i/İ farkı gözetmeden) geçiyorsa satır uyar. Saf mantıktır; test edilebilir.
 */
final class BookSearch {

    private static final Locale TR = Locale.forLanguageTag("tr");

    private BookSearch() {
    }

    /**
     * @param row  tablo satırı
     * @param text aranan metin; boşsa her satır uyar
     * @return satır aramaya uyuyorsa {@code true}
     */
    static boolean matches(BookRow row, String text) {
        if (text == null || text.isBlank()) {
            return true;
        }
        String needle = normalize(text.strip());
        return normalize(row.title()).contains(needle)
                || normalize(row.authors()).contains(needle)
                || normalize(row.isbn()).contains(needle);
    }

    private static String normalize(String value) {
        return value == null ? "" : value.toLowerCase(TR);
    }
}
