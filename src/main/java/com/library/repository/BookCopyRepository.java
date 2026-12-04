package com.library.repository;

import com.library.domain.enums.CopyStatus;
import com.library.domain.model.BookCopy;

import java.util.List;
import java.util.Optional;

/**
 * {@link BookCopy} varlığı için repository sözleşmesi.
 *
 * <p><b>Kilitleme:</b> Ödünç verme gibi "oku, kontrol et, değiştir" akışlarında iki kullanıcının aynı
 * nüshayı aynı anda almasını engellemek için {@link #findByIdForUpdate(Long)} kullanılır.</p>
 */
public interface BookCopyRepository extends Repository<BookCopy, Long> {

    /**
     * @param barcode barkod (tam eşleşme)
     * @return bulunan nüsha veya boş {@link Optional}
     */
    Optional<BookCopy> findByBarcode(String barcode);

    /**
     * @param barcode barkod
     * @return bu barkodlu nüsha varsa {@code true}
     */
    boolean existsByBarcode(String barcode);

    /**
     * @param bookId kitabın kimliği
     * @return kitabın tüm nüshaları, kimliğe göre sıralı
     */
    List<BookCopy> findByBookId(Long bookId);

    /**
     * @param bookId kitabın kimliği
     * @param status aranan durum
     * @return kitabın o durumdaki nüshaları, kimliğe göre sıralı
     */
    List<BookCopy> findByBookIdAndStatus(Long bookId, CopyStatus status);

    /**
     * @param bookId kitabın kimliği
     * @param status sayılacak durum
     * @return kitabın o durumdaki nüsha sayısı
     */
    long countByBookIdAndStatus(Long bookId, CopyStatus status);

    /**
     * Nüshayı satır kilidiyle ({@code SELECT ... FOR UPDATE}) okur. Kilit, açık transaction bitene
     * kadar tutulur; aynı nüshayı kilitlemeye çalışan diğer transaction'lar bekler.
     *
     * <p><b>Yalnızca açık bir transaction içinde anlamlıdır.</b> Transaction dışında çağrılırsa kilit
     * sorgu biter bitmez serbest kalır ve bir koruma sağlamaz.</p>
     *
     * @param id nüshanın kimliği
     * @return kilitlenmiş nüsha veya kayıt yoksa boş {@link Optional}
     */
    Optional<BookCopy> findByIdForUpdate(Long id);

    /**
     * @param status sayılacak durum
     * @return tüm kitaplardaki o durumdaki nüsha sayısı (kontrol paneli için)
     */
    long countByStatus(CopyStatus status);
}
