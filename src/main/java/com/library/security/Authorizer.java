package com.library.security;

import com.library.domain.enums.Role;
import com.library.domain.exception.AuthenticationException;
import com.library.domain.exception.AuthorizationException;

import java.util.Objects;
import java.util.Set;

/**
 * Rol bazlı yetki denetimi. Yetki kuralları <b>servis katmanında</b> uygulanır; arayüzde bir
 * düğmeyi gizlemek güvenlik sağlamaz, yalnızca kullanım kolaylığıdır.
 *
 * <p>Oturum yoksa {@link AuthenticationException}, rol yetersizse {@link AuthorizationException}
 * fırlatılır.</p>
 */
public final class Authorizer {

    private final SessionContext sessionContext;

    public Authorizer(SessionContext sessionContext) {
        this.sessionContext = Objects.requireNonNull(sessionContext, "sessionContext");
    }

    /**
     * @param allowed izin verilen roller (en az bir tane)
     * @return oturumdaki kullanıcı
     * @throws AuthenticationException oturum yoksa
     * @throws AuthorizationException  kullanıcının rolü izinli roller arasında değilse
     */
    public AuthenticatedUser requireRole(Role... allowed) {
        if (allowed == null || allowed.length == 0) {
            throw new IllegalArgumentException("En az bir rol verilmelidir.");
        }
        AuthenticatedUser user = sessionContext.requireCurrent();
        if (!Set.of(allowed).contains(user.role())) {
            throw new AuthorizationException("Bu işlem için yetkiniz yok.");
        }
        return user;
    }

    /**
     * @return oturumdaki kullanıcı (herhangi bir rol); katalog arama gibi herkese açık okumalar için
     * @throws AuthenticationException oturum yoksa
     */
    public AuthenticatedUser requireAuthenticated() {
        return sessionContext.requireCurrent();
    }

    /**
     * @return oturumdaki kullanıcı (ADMIN veya LIBRARIAN)
     */
    public AuthenticatedUser requireStaff() {
        return requireRole(Role.ADMIN, Role.LIBRARIAN);
    }

    /**
     * @return oturumdaki kullanıcı (ADMIN)
     */
    public AuthenticatedUser requireAdmin() {
        return requireRole(Role.ADMIN);
    }
}
