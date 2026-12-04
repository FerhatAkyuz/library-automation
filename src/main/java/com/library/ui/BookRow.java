package com.library.ui;

import com.library.domain.model.Author;
import com.library.domain.model.Book;
import com.library.domain.model.Category;

import java.util.stream.Collectors;

/**
 * Katalog tablosunda bir satır: kitabın tabloda gösterilecek düz (metin) özeti.
 *
 * @param id          kitap kimliği
 * @param isbn        ISBN; yoksa boş metin
 * @param title       başlık
 * @param authors     yazarlar (virgülle ayrılmış)
 * @param categories  kategoriler (virgülle ayrılmış)
 * @param publisher   yayınevi; yoksa boş metin
 * @param publishYear yayın yılı; yoksa boş metin
 * @param available   rafta olan nüsha sayısı
 * @param total       toplam nüsha sayısı
 */
public record BookRow(Long id, String isbn, String title, String authors, String categories,
                      String publisher, String publishYear, long available, long total) {

    /**
     * @param book      kitap (yazar ve kategorileriyle yüklenmiş)
     * @param available rafta olan nüsha sayısı
     * @param total     toplam nüsha sayısı
     * @return tablo satırı
     */
    public static BookRow from(Book book, long available, long total) {
        return new BookRow(
                book.getId(),
                book.getIsbn() == null ? "" : book.getIsbn(),
                book.getTitle(),
                book.getAuthors().stream().map(Author::getFullName).collect(Collectors.joining(", ")),
                book.getCategories().stream().map(Category::getName).collect(Collectors.joining(", ")),
                book.getPublisher() == null ? "" : book.getPublisher().getName(),
                book.getPublishYear() == null ? "" : String.valueOf(book.getPublishYear()),
                available,
                total);
    }

    /**
     * @return "müsait / toplam" biçiminde nüsha özeti
     */
    public String copiesText() {
        return available + " / " + total;
    }
}
