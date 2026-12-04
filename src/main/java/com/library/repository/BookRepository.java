package com.library.repository;

import com.library.domain.model.Book;

import java.util.List;
import java.util.Optional;

/**
 * {@link Book} varlığı için repository sözleşmesi.
 *
 * <p><b>Okuma sözleşmesi:</b> Bu repository'den dönen her kitap <b>tam yüklenmiştir</b>: yayınevi,
 * yazarlar (ada göre sıralı) ve kategoriler (ada göre sıralı) nesnenin içindedir. Çağıranın ayrıca
 * sorgu yapması gerekmez.</p>
 *
 * <p><b>Yazma sözleşmesi ({@link #save(Book)}):</b></p>
 * <ul>
 *   <li>Kitap ve ilişkileri ({@code book_authors}, {@code book_categories}) <b>tek transaction</b>'da
 *       yazılır; herhangi bir adım başarısız olursa hiçbir şey kalıcı olmaz. Dışarıda zaten açık
 *       bir transaction varsa ona katılır.</li>
 *   <li>İlişkiler kitabın {@code authors}/{@code categories} listelerine <b>eşitlenir</b>: listede
 *       olmayan eski bağlantılar silinir, yeni olanlar eklenir.</li>
 *   <li>Yayınevi, yazarlar ve kategoriler <b>önceden kaydedilmiş</b> olmalıdır. Repository onları
 *       otomatik kaydetmez (gizli yan etki olmasın diye); kaydedilmemiş biri varsa
 *       {@code ValidationException} fırlatılır.</li>
 *   <li>Aynı ISBN ikinci kez kaydedilirse {@code BusinessRuleException} fırlatılır.</li>
 * </ul>
 */
public interface BookRepository extends Repository<Book, Long> {

    /**
     * ISBN ile arar. Girdi, {@link Book#normalizeIsbn(String)} ile normalleştirilir; tireli veya
     * boşluklu yazım da bulunur.
     *
     * @param isbn ISBN-10 veya ISBN-13
     * @return bulunan kitap; ISBN boşsa veya kayıt yoksa boş {@link Optional}
     * @throws com.library.domain.exception.ValidationException ISBN geçersizse
     */
    Optional<Book> findByIsbn(String isbn);

    /**
     * @param isbn ISBN-10 veya ISBN-13 (tireli yazım kabul edilir)
     * @return bu ISBN'li bir kitap varsa {@code true}; ISBN boşsa {@code false}
     * @throws com.library.domain.exception.ValidationException ISBN geçersizse
     */
    boolean existsByIsbn(String isbn);

    /**
     * Başlığının herhangi bir yerinde verilen metin geçen kitapları arar (büyük/küçük harf duyarsız).
     * {@code %} ve {@code _} joker değil, düz karakter olarak aranır.
     *
     * @param fragment aranan metin
     * @return eşleşen kitaplar, başlığa ve kimliğe göre sıralı
     */
    List<Book> searchByTitle(String fragment);

    /**
     * @param authorId yazarın kimliği
     * @return yazarın kitapları, başlığa ve kimliğe göre sıralı
     */
    List<Book> findByAuthorId(Long authorId);

    /**
     * @param categoryId kategorinin kimliği
     * @return kategorideki kitaplar, başlığa ve kimliğe göre sıralı
     */
    List<Book> findByCategoryId(Long categoryId);

    /**
     * @param publisherId yayınevinin kimliği
     * @return yayınevinin kitapları, başlığa ve kimliğe göre sıralı
     */
    List<Book> findByPublisherId(Long publisherId);
}
