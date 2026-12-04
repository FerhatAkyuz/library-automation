package com.library.domain.exception;

/**
 * Kimlik doğrulama hatası: giriş bilgileri yanlış, hesap pasif veya oturum açılmamış.
 *
 * <p>Giriş hatasında mesaj bilerek genel tutulur ("Kullanıcı adı veya şifre hatalı"); böylece
 * saldırgan bir kullanıcı adının var olup olmadığını anlayamaz.</p>
 */
public class AuthenticationException extends AppException {

    private static final long serialVersionUID = 1L;

    /**
     * @param message kullanıcıya gösterilebilir açıklama
     */
    public AuthenticationException(String message) {
        super(message);
    }
}
