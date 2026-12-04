package com.library.dto;

import java.util.List;

/**
 * Kitap oluşturma ve güncelleme için girdi bilgileri. Yayınevi, yazar ve kategoriler nesne değil
 * <b>kimlik</b> olarak verilir; servis bunları veritabanından çözer. Böylece arayüz katmanı
 * entity grafı kurmak zorunda kalmaz.
 *
 * @param isbn        ISBN-10/13 (isteğe bağlı)
 * @param title       başlık (zorunlu)
 * @param publisherId yayınevi kimliği (isteğe bağlı)
 * @param publishYear yayın yılı (isteğe bağlı)
 * @param language    dil (isteğe bağlı)
 * @param pageCount   sayfa sayısı (isteğe bağlı)
 * @param description açıklama (isteğe bağlı)
 * @param authorIds   yazar kimlikleri; {@code null} boş liste sayılır
 * @param categoryIds kategori kimlikleri; {@code null} boş liste sayılır
 */
public record BookDetails(String isbn,
                          String title,
                          Long publisherId,
                          Integer publishYear,
                          String language,
                          Integer pageCount,
                          String description,
                          List<Long> authorIds,
                          List<Long> categoryIds) {

    public BookDetails {
        authorIds = authorIds == null ? List.of() : List.copyOf(authorIds);
        categoryIds = categoryIds == null ? List.of() : List.copyOf(categoryIds);
    }
}
