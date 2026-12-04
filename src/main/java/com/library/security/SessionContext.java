package com.library.security;

import com.library.domain.exception.AuthenticationException;

import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Oturum açmış kullanıcıyı tutar. Masaüstü uygulamasında tek kullanıcı oturumu vardır; bu yüzden
 * uygulama genelinde tek örnek kullanılır (global statik değil, bağımlılık olarak verilir).
 * Alan, farklı thread'lerden (ör. JavaFX ve arka plan görevleri) güvenle okunur.
 */
public final class SessionContext {

    private final AtomicReference<AuthenticatedUser> current = new AtomicReference<>();

    /**
     * @param user oturumu açılan kullanıcı; varsa önceki oturumun yerini alır
     */
    public void start(AuthenticatedUser user) {
        current.set(Objects.requireNonNull(user, "user"));
    }

    /** Oturumu kapatır; oturum yoksa bir şey yapmaz. */
    public void clear() {
        current.set(null);
    }

    /**
     * @return oturumdaki kullanıcı; oturum yoksa boş
     */
    public Optional<AuthenticatedUser> current() {
        return Optional.ofNullable(current.get());
    }

    /**
     * @return oturumdaki kullanıcı
     * @throws AuthenticationException oturum açılmamışsa
     */
    public AuthenticatedUser requireCurrent() {
        AuthenticatedUser user = current.get();
        if (user == null) {
            throw new AuthenticationException("Bu işlem için oturum açılmalıdır.");
        }
        return user;
    }
}
