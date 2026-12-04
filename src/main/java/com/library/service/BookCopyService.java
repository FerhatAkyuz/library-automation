package com.library.service;

import com.library.domain.model.BookCopy;

import java.util.List;
import java.util.Optional;

/**
 * Fiziksel kitap nüshalarının yönetimi. Okuma işlemleri oturum açmış herkese, değiştirme
 * işlemleri personele, nüsha silme yöneticiye açıktır.
 *
 * <p>Ödünç verme ve iade, nüsha durumunu {@link LoanService} üzerinden değiştirir; bu serviste
 * yalnızca stok yönetimi (ekleme, raf, kayıp/hasar/kurtarma, silme) vardır.</p>
 */
public interface BookCopyService {

    /**
     * @throws com.library.domain.exception.NotFoundException     kitap yoksa
     * @throws com.library.domain.exception.BusinessRuleException barkod başka bir nüshada kayıtlıysa
     */
    BookCopy addCopy(Long bookId, String barcode, String shelfLocation);

    BookCopy updateShelfLocation(Long copyId, String shelfLocation);

    /**
     * @throws com.library.domain.exception.BusinessRuleException nüsha ödünçteyse (önce iade alınmalı)
     */
    BookCopy markLost(Long copyId);

    /**
     * @throws com.library.domain.exception.BusinessRuleException nüsha ödünçteyse veya zaten kayıp/hasarlıysa
     */
    BookCopy markDamaged(Long copyId);

    /**
     * Kayıp veya hasarlı nüshayı rafa döndürür.
     */
    BookCopy markRecovered(Long copyId);

    /**
     * Nüshayı siler (yönetici).
     *
     * @throws com.library.domain.exception.BusinessRuleException nüshanın ödünç geçmişi varsa
     */
    void removeCopy(Long copyId);

    BookCopy getById(Long copyId);

    Optional<BookCopy> findByBarcode(String barcode);

    List<BookCopy> listByBookId(Long bookId);

    /**
     * @return kitabın şu anda rafta olan (ödünç verilebilir) nüsha sayısı
     */
    long countAvailable(Long bookId);
}
