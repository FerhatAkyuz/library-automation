package com.library.domain.exception;

/**
 * Girdi geçerli olduğu halde işlem bir <b>iş kuralına</b> aykırı olduğunda fırlatılır.
 *
 * <p>Örnekler: üyenin ödünç limiti dolu, ödenmemiş ceza borcu eşiği aşılmış, nüsha zaten
 * ödünçte, süre uzatma hakkı bitmiş. Girdinin kendisi biçimsel olarak doğrudur; engelleyen,
 * <b>sistemin o anki durumudur</b>.</p>
 *
 * <p>{@link ValidationException}'dan farkı: aynı girdiyle işlem, durum değişince (ör. ceza
 * ödenince) başarılı olabilir.</p>
 *
 * <p>Mesaj, kullanıcıya doğrudan gösterilebilecek açıklıkta yazılmalıdır
 * (ör. "Üyenin 3 aktif ödüncü var; limit aşılamaz.").</p>
 */
public class BusinessRuleException extends AppException {

    private static final long serialVersionUID = 1L;

    /**
     * @param message ihlal edilen kuralın kullanıcıya gösterilebilir açıklaması
     */
    public BusinessRuleException(String message) {
        super(message);
    }
}
