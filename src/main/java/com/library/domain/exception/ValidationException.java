package com.library.domain.exception;

/**
 * Kullanıcının veya çağıran kodun verdiği girdi geçersiz olduğunda fırlatılır.
 *
 * <p>Örnekler: boş kitap başlığı, geçersiz ISBN, negatif sayfa sayısı. Hatanın nedeni
 * <b>tek bir değerin kendisindedir</b> ve değer düzeltilince işlem tekrar denenebilir.</p>
 *
 * <p>Diğer türlerden farkı: sistemin durumuna bakmaz. "Üyenin ödünç limiti dolu" gibi duruma
 * bağlı kontroller {@link BusinessRuleException}'a aittir.</p>
 *
 * <p>İsteğe bağlı olarak hatanın hangi alandan kaynaklandığı ({@link #getField()}) taşınır; arayüz
 * ileride ilgili form alanını işaretlemek için bunu kullanabilir.</p>
 */
public class ValidationException extends AppException {

    private static final long serialVersionUID = 1L;

    private final String field;

    /**
     * Alan bilgisi olmadan doğrulama hatası oluşturur.
     *
     * @param message hatanın açıklaması
     */
    public ValidationException(String message) {
        this(null, message);
    }

    /**
     * Belirli bir alana ait doğrulama hatası oluşturur.
     *
     * @param field   hatalı alanın kullanıcıya gösterilen adı (ör. "Kitap başlığı"); bilinmiyorsa
     *                {@code null}
     * @param message hatanın açıklaması
     */
    public ValidationException(String field, String message) {
        super(message);
        this.field = field;
    }

    /**
     * @return hatalı alanın adı; belirtilmemişse {@code null}
     */
    public String getField() {
        return field;
    }
}
