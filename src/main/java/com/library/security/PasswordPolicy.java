package com.library.security;

import com.library.domain.exception.ValidationException;

import java.nio.charset.StandardCharsets;

/**
 * Yeni şifreler için kurallar. Giriş (login) sırasında uygulanmaz; yalnızca şifre
 * belirlenirken/değiştirilirken kullanılır.
 *
 * <p>BCrypt yalnızca ilk 72 baytı işlediği için üst sınır bayt olarak denetlenir.</p>
 */
public final class PasswordPolicy {

    public static final int MIN_LENGTH = 8;
    public static final int MAX_BYTES = 72;

    private PasswordPolicy() {
    }

    /**
     * @param password denetlenecek şifre
     * @throws ValidationException boşsa, çok kısaysa, harf veya rakam içermiyorsa ya da 72 bayttan uzunsa
     */
    public static void validate(String password) {
        if (password == null || password.isBlank()) {
            throw new ValidationException("Şifre", "Şifre boş olamaz.");
        }
        if (password.length() < MIN_LENGTH) {
            throw new ValidationException("Şifre", "Şifre en az " + MIN_LENGTH + " karakter olmalıdır.");
        }
        if (password.getBytes(StandardCharsets.UTF_8).length > MAX_BYTES) {
            throw new ValidationException("Şifre", "Şifre en fazla " + MAX_BYTES + " bayt olabilir.");
        }
        boolean hasLetter = password.chars().anyMatch(Character::isLetter);
        boolean hasDigit = password.chars().anyMatch(Character::isDigit);
        if (!hasLetter || !hasDigit) {
            throw new ValidationException("Şifre", "Şifre en az bir harf ve bir rakam içermelidir.");
        }
    }
}
