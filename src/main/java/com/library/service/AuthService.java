package com.library.service;

import com.library.security.AuthenticatedUser;

/**
 * Giriş ve çıkış işlemleri.
 */
public interface AuthService {

    /**
     * Kullanıcıyı doğrular ve oturumu başlatır.
     *
     * @param username kullanıcı adı (büyük/küçük harf duyarsız)
     * @param password düz şifre
     * @return oturumu açılan kullanıcı
     * @throws com.library.domain.exception.AuthenticationException bilgiler yanlışsa veya hesap pasifse
     */
    AuthenticatedUser login(String username, String password);

    /** Oturumu kapatır. */
    void logout();
}
