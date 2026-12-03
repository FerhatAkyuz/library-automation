package com.library.util;

import com.library.domain.exception.ValidationException;

/**
 * Entity sınıflarının ortak kullandığı, bağımlılığı olmayan doğrulama yardımcılarıdır.
 *
 * <p>Amaç, "boş olamaz" ve "en fazla N karakter" gibi kuralların her entity'de tekrar
 * yazılmasını önlemektir (DRY). Metotlar değeri doğrular ve <b>temizlenmiş (strip edilmiş)
 * halini</b> döndürür; böylece çağıran taraf tek satırda hem doğrulayıp hem atayabilir.</p>
 *
 * <p>Geçersiz değerlerde {@link ValidationException} fırlatılır. İstisna, hatalı alanın adını da
 * taşır ({@link ValidationException#getField()}).</p>
 */
public final class Validation {

    private Validation() {
        // Yalnızca statik metotlar içerir; örneklenemez.
    }

    /**
     * Zorunlu metin alanını doğrular.
     *
     * @param value     doğrulanacak değer
     * @param fieldName hata mesajında görünecek alan adı
     * @param maxLength izin verilen en fazla karakter sayısı
     * @return baştaki/sondaki boşlukları atılmış değer
     * @throws ValidationException değer {@code null}, boş veya çok uzunsa
     */
    public static String requireText(String value, String fieldName, int maxLength) {
        if (value == null || value.isBlank()) {
            throw new ValidationException(fieldName, fieldName + " boş olamaz.");
        }
        return checkLength(value.strip(), fieldName, maxLength);
    }

    /**
     * İsteğe bağlı metin alanını doğrular. Boş veya {@code null} değer "yok" kabul edilir.
     *
     * @param value     doğrulanacak değer
     * @param fieldName hata mesajında görünecek alan adı
     * @param maxLength izin verilen en fazla karakter sayısı
     * @return temizlenmiş değer; girdi boşsa {@code null}
     * @throws ValidationException değer çok uzunsa
     */
    public static String optionalText(String value, String fieldName, int maxLength) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return checkLength(value.strip(), fieldName, maxLength);
    }

    /**
     * İsteğe bağlı tam sayı alanının izin verilen aralıkta olduğunu doğrular.
     *
     * @param value     doğrulanacak değer; {@code null} "yok" demektir
     * @param fieldName hata mesajında görünecek alan adı
     * @param min       alt sınır (dahil)
     * @param max       üst sınır (dahil)
     * @return aynı değer
     * @throws ValidationException değer aralığın dışındaysa
     */
    public static Integer optionalInRange(Integer value, String fieldName, int min, int max) {
        if (value != null && (value < min || value > max)) {
            throw new ValidationException(fieldName,
                    fieldName + " " + min + " ile " + max + " arasında olmalıdır: " + value);
        }
        return value;
    }

    private static String checkLength(String value, String fieldName, int maxLength) {
        if (value.length() > maxLength) {
            throw new ValidationException(fieldName,
                    fieldName + " en fazla " + maxLength + " karakter olabilir.");
        }
        return value;
    }
}
