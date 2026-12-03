package com.library.domain.exception;

/**
 * Uygulamanın kendi ürettiği tüm hataların ortak atasıdır.
 *
 * <p>Hiyerarşi:</p>
 * <pre>
 * RuntimeException
 *  └── AppException (soyut)
 *       ├── ValidationException     girdi geçersiz
 *       ├── BusinessRuleException   iş kuralı ihlali
 *       ├── NotFoundException       kayıt bulunamadı
 *       └── DataAccessException     veritabanı/altyapı hatası
 * </pre>
 *
 * <p><b>Neden unchecked ({@link RuntimeException})?</b> Hatalar çoğunlukla bulundukları yerde
 * çözülemez; kullanıcıya gösterilmek üzere en üst katmana (JavaFX controller) kadar taşınır.
 * Checked exception olsaydı her katmanın imzasına {@code throws} yazmak gerekirdi ve arayüzler
 * kirlenirdi.</p>
 *
 * <p><b>Neden soyut?</b> Doğrudan {@code new AppException(...)} yazılamaz; hata fırlatan kod,
 * hatanın <i>türünü</i> seçmek zorundadır. Böylece üst katman, türe göre doğru davranışı seçebilir
 * (ör. {@code ValidationException} için formda uyarı, {@code DataAccessException} için genel hata
 * penceresi).</p>
 *
 * <p>Controller katmanı yalnızca {@code AppException} yakalar; bunun dışında kalan istisnalar
 * (NullPointerException vb.) programlama hatasıdır ve loglanıp genel hata olarak gösterilir.</p>
 */
public abstract class AppException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    /**
     * @param message kullanıcıya gösterilebilecek açıklayıcı mesaj
     */
    protected AppException(String message) {
        super(message);
    }

    /**
     * @param message kullanıcıya gösterilebilecek açıklayıcı mesaj
     * @param cause   hataya yol açan asıl istisna (ör. {@link java.sql.SQLException})
     */
    protected AppException(String message, Throwable cause) {
        super(message, cause);
    }
}
