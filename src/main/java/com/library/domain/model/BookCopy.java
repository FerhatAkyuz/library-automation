package com.library.domain.model;

import com.library.domain.enums.CopyStatus;
import com.library.domain.exception.BusinessRuleException;
import com.library.domain.exception.ValidationException;
import com.library.util.Validation;

import java.util.Objects;

/**
 * Bir kitabın rafta duran fiziksel nüshası. {@link Book} eseri, {@code BookCopy} ise tek bir cildi
 * temsil eder; ödünç işlemleri her zaman nüshaya bağlanır.
 *
 * <p><b>Durum geçişleri</b> yalnızca bu sınıftaki metotlarla yapılır:
 * {@code AVAILABLE -> LOANED -> AVAILABLE}, iade sırada rezervasyon varsa
 * {@code LOANED -> RESERVED -> LOANED}. {@code LOST} ve {@code DAMAGED} nüshalar ödünç verilemez.
 * Geçersiz geçiş {@link BusinessRuleException} fırlatır.</p>
 *
 * <p><b>Kitap referansı:</b> Nüsha, kitabı nesne olarak değil yalnızca {@code bookId} ile tutar;
 * böylece bir nüshayı okumak kitabın yazar/kategori yüklemesini tetiklemez.</p>
 *
 * <p><b>equals / hashCode:</b> {@link BaseEntity}'den miras alınır (kimliğe dayalı). Barkod benzersiz
 * olsa da düzeltilebilir bir alandır.</p>
 */
public final class BookCopy extends BaseEntity {

    /** Barkod için izin verilen en fazla uzunluk ({@code book_copies.barcode VARCHAR(30)}). */
    public static final int BARCODE_MAX_LENGTH = 30;

    /** Raf konumu için izin verilen en fazla uzunluk ({@code shelf_location VARCHAR(30)}). */
    public static final int SHELF_MAX_LENGTH = 30;

    private Long bookId;
    private String barcode;
    private String shelfLocation;
    private CopyStatus status = CopyStatus.AVAILABLE;

    /** Veritabanı satırından nesne üretirken (RowMapper) kullanılır. */
    public BookCopy() {
        super();
    }

    /**
     * @param bookId  nüshanın ait olduğu kitabın kimliği (kaydedilmiş bir kitap)
     * @param barcode benzersiz barkod
     * @throws ValidationException kitap kimliği boşsa veya barkod geçersizse
     */
    public BookCopy(Long bookId, String barcode) {
        super();
        setBookId(bookId);
        setBarcode(barcode);
    }

    /**
     * @return kitabın kimliği
     */
    public Long getBookId() {
        return bookId;
    }

    /**
     * @param bookId kitabın kimliği
     * @throws ValidationException {@code null} ise
     */
    public void setBookId(Long bookId) {
        if (bookId == null) {
            throw new ValidationException("Kitap", "Nüshanın kitabı boş olamaz.");
        }
        this.bookId = bookId;
    }

    /**
     * @return barkod
     */
    public String getBarcode() {
        return barcode;
    }

    /**
     * @param barcode barkod (kırpılarak saklanır)
     * @throws ValidationException boş veya çok uzunsa
     */
    public void setBarcode(String barcode) {
        this.barcode = Validation.requireText(barcode, "Barkod", BARCODE_MAX_LENGTH);
    }

    /**
     * @return raf konumu; girilmemişse {@code null}
     */
    public String getShelfLocation() {
        return shelfLocation;
    }

    /**
     * @param shelfLocation raf konumu; boşsa {@code null} saklanır
     * @throws ValidationException çok uzunsa
     */
    public void setShelfLocation(String shelfLocation) {
        this.shelfLocation = Validation.optionalText(shelfLocation, "Raf konumu", SHELF_MAX_LENGTH);
    }

    /**
     * @return güncel durum
     */
    public CopyStatus getStatus() {
        return status;
    }

    /**
     * Durumu doğrudan atar. Yalnızca veritabanından okurken (RowMapper) kullanılmalıdır; iş akışında
     * {@link #markLoaned()}, {@link #markReturned()} gibi geçiş metotları kullanılır.
     *
     * @param status durum
     */
    public void setStatus(CopyStatus status) {
        this.status = Objects.requireNonNull(status, "status");
    }

    /**
     * Nüshayı ödünç verilmiş yapar. {@code AVAILABLE} nüsha herkese, {@code RESERVED} nüsha yalnızca
     * rezervasyon sahibine verilebilir (bu ayrımı servis yapar; burada ikisine de izin verilir).
     *
     * @throws BusinessRuleException nüsha ödünç verilebilir durumda değilse
     */
    public void markLoaned() {
        if (status != CopyStatus.AVAILABLE && status != CopyStatus.RESERVED) {
            throw new BusinessRuleException(
                    "Nüsha ödünç verilemez, durumu: " + status.getDisplayName() + " (" + barcode + ")");
        }
        status = CopyStatus.LOANED;
    }

    /**
     * İade: nüshayı rafa döndürür.
     *
     * @throws BusinessRuleException nüsha zaten ödünçte değilse (çift iade engellenir)
     */
    public void markReturned() {
        requireLoaned("iade edilemez");
        status = CopyStatus.AVAILABLE;
    }

    /**
     * İade edilen nüshayı sıradaki rezervasyon sahibi için ayırır.
     *
     * @throws BusinessRuleException nüsha ödünçte değilse
     */
    public void markReserved() {
        requireLoaned("rezerve edilemez");
        status = CopyStatus.RESERVED;
    }

    /**
     * Nüshayı kayıp olarak işaretler.
     *
     * @throws BusinessRuleException zaten kayıpsa
     */
    public void markLost() {
        if (status == CopyStatus.LOST) {
            throw new BusinessRuleException("Nüsha zaten kayıp: " + barcode);
        }
        status = CopyStatus.LOST;
    }

    /**
     * Nüshayı hasarlı olarak işaretler. Ödünçteki nüsha önce iade alınmalıdır.
     *
     * @throws BusinessRuleException nüsha ödünçteyse veya zaten hasarlı/kayıpsa
     */
    public void markDamaged() {
        if (status == CopyStatus.LOANED || status == CopyStatus.LOST || status == CopyStatus.DAMAGED) {
            throw new BusinessRuleException(
                    "Nüsha hasarlı işaretlenemez, durumu: " + status.getDisplayName() + " (" + barcode + ")");
        }
        status = CopyStatus.DAMAGED;
    }

    /**
     * Kayıp veya hasarlı nüshayı onarım/bulunma sonrası rafa döndürür.
     *
     * @throws BusinessRuleException nüsha kayıp veya hasarlı değilse
     */
    public void markRecovered() {
        if (status != CopyStatus.LOST && status != CopyStatus.DAMAGED) {
            throw new BusinessRuleException(
                    "Yalnızca kayıp veya hasarlı nüsha kurtarılabilir, durumu: " + status.getDisplayName());
        }
        status = CopyStatus.AVAILABLE;
    }

    private void requireLoaned(String action) {
        if (status != CopyStatus.LOANED) {
            throw new BusinessRuleException(
                    "Nüsha " + action + ", durumu: " + status.getDisplayName() + " (" + barcode + ")");
        }
    }

    @Override
    public String toString() {
        return "BookCopy{id=" + getId() + ", barcode=" + barcode + ", status=" + status.name() + '}';
    }
}
