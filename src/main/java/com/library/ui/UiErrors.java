package com.library.ui;

import com.library.domain.exception.AppException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Hataları kullanıcıya gösterilecek metne çevirir.
 *
 * <p>{@link AppException} mesajları kullanıcıya gösterilmek üzere yazılmıştır. Diğer istisnalar
 * (NullPointerException vb.) programlama hatasıdır: ayrıntı loglanır, kullanıcıya genel bir mesaj
 * gösterilir; böylece iç bilgiler sızmaz.</p>
 */
public final class UiErrors {

    static final String GENERIC_MESSAGE = "Beklenmeyen bir hata oluştu. Ayrıntılar günlüğe yazıldı.";

    private static final Logger LOG = LoggerFactory.getLogger(UiErrors.class);

    private UiErrors() {
    }

    /**
     * @param error işlem sırasında oluşan hata
     * @return kullanıcıya gösterilecek mesaj
     */
    public static String messageFor(Throwable error) {
        if (error instanceof AppException) {
            return error.getMessage();
        }
        LOG.error("Beklenmeyen hata", error);
        return GENERIC_MESSAGE;
    }

    /**
     * Başlatma hataları. Yapılandırma hataları ({@link IllegalStateException}) kullanıcının
     * düzeltebileceği, değer içermeyen mesajlardır; bu yüzden olduğu gibi gösterilir.
     *
     * @param error başlatma hatası
     * @return kullanıcıya gösterilecek mesaj
     */
    public static String startupMessage(Throwable error) {
        if (error instanceof IllegalStateException && error.getMessage() != null) {
            return error.getMessage();
        }
        LOG.error("Başlatma hatası", error);
        return "Veritabanına bağlanılamadı veya beklenmeyen bir hata oluştu. "
                + "PostgreSQL'in çalıştığını (docker compose up -d) ve .env ayarlarını kontrol edin.";
    }
}
