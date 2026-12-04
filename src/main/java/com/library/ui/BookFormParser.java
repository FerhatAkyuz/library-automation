package com.library.ui;

import com.library.domain.exception.ValidationException;

/**
 * Kitap formundaki ham metin girdilerini ayrıştırır. Arayüzden bağımsız olduğu için test edilebilir.
 */
public final class BookFormParser {

    private BookFormParser() {
    }

    /**
     * @param text      kullanıcının yazdığı metin
     * @param fieldName hata mesajında görünecek alan adı
     * @return tam sayı; metin boşsa {@code null}
     * @throws ValidationException metin sayı değilse
     */
    public static Integer parseOptionalInt(String text, String fieldName) {
        if (text == null || text.isBlank()) {
            return null;
        }
        try {
            return Integer.valueOf(text.strip());
        } catch (NumberFormatException e) {
            throw new ValidationException(fieldName, fieldName + " bir sayı olmalıdır: " + text.strip());
        }
    }

    /**
     * @return kırpılmış metin; boş veya {@code null} ise {@code null}
     */
    public static String blankToNull(String text) {
        if (text == null || text.isBlank()) {
            return null;
        }
        return text.strip();
    }
}
