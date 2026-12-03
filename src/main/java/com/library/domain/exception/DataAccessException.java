package com.library.domain.exception;

/**
 * Veritabanı veya diğer altyapı erişimi sırasında beklenmeyen bir hata oluştuğunda fırlatılır.
 *
 * <p>Örnekler: bağlantı kurulamadı, SQL hatası, transaction geri alınamadı. Repository
 * implementasyonları, JDBC'nin checked {@link java.sql.SQLException} istisnasını yakalayıp bu
 * türe <b>asıl hatayı {@code cause} olarak ekleyerek</b> sarar. Böylece:</p>
 * <ul>
 *   <li>Üst katmanlar {@code java.sql} paketine bağımlı olmaz (katman izolasyonu),</li>
 *   <li>asıl hata ve yığın izi (stack trace) kaybolmaz, loglarda görünür.</li>
 * </ul>
 *
 * <p>Bu hata kullanıcının düzeltebileceği bir şey değildir; arayüz teknik ayrıntıyı göstermeden
 * genel bir mesaj ("Veritabanı işlemi başarısız oldu") sunmalı, ayrıntıyı loga yazmalıdır.</p>
 */
public class DataAccessException extends AppException {

    private static final long serialVersionUID = 1L;

    /**
     * @param message hatanın kısa açıklaması (ör. "Kitap kaydedilemedi")
     * @param cause   asıl hata; yığın izinin korunması için zorunludur
     */
    public DataAccessException(String message, Throwable cause) {
        super(message, cause);
    }
}
