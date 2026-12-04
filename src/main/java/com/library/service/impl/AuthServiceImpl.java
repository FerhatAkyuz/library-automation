package com.library.service.impl;

import com.library.domain.exception.AuthenticationException;
import com.library.domain.model.User;
import com.library.repository.UserRepository;
import com.library.security.AuthenticatedUser;
import com.library.security.PasswordHasher;
import com.library.security.SessionContext;
import com.library.service.AuthService;

import java.util.Objects;
import java.util.Optional;

/**
 * Kullanıcı adı ve şifre ile giriş.
 *
 * <p><b>Güvenlik notları:</b></p>
 * <ul>
 *   <li>Yanlış kullanıcı adı ile yanlış şifre aynı mesajı verir (kullanıcı adı sızdırılmaz).</li>
 *   <li>Kullanıcı bulunamasa bile sahte bir hash ile karşılaştırma yapılır; böylece yanıt süresi
 *       kullanıcı adının varlığını belli etmez.</li>
 *   <li>Pasif hesap bilgisi yalnızca şifre doğruysa söylenir.</li>
 * </ul>
 */
public final class AuthServiceImpl implements AuthService {

    static final String INVALID_CREDENTIALS = "Kullanıcı adı veya şifre hatalı.";
    static final String INACTIVE_ACCOUNT = "Hesap pasif durumda; yöneticiyle iletişime geçin.";

    private final UserRepository userRepository;
    private final PasswordHasher passwordHasher;
    private final SessionContext sessionContext;
    private final String dummyHash;

    public AuthServiceImpl(UserRepository userRepository,
                           PasswordHasher passwordHasher,
                           SessionContext sessionContext) {
        this.userRepository = Objects.requireNonNull(userRepository, "userRepository");
        this.passwordHasher = Objects.requireNonNull(passwordHasher, "passwordHasher");
        this.sessionContext = Objects.requireNonNull(sessionContext, "sessionContext");
        this.dummyHash = passwordHasher.hash("zamanlama-korumasi-1");
    }

    @Override
    public AuthenticatedUser login(String username, String password) {
        Optional<User> found = (username == null || username.isBlank())
                ? Optional.empty()
                : userRepository.findByUsername(username);

        if (found.isEmpty()) {
            passwordHasher.matches(password, dummyHash);
            throw new AuthenticationException(INVALID_CREDENTIALS);
        }

        User user = found.get();
        if (!passwordHasher.matches(password, user.getPasswordHash())) {
            throw new AuthenticationException(INVALID_CREDENTIALS);
        }
        if (!user.isActive()) {
            throw new AuthenticationException(INACTIVE_ACCOUNT);
        }

        AuthenticatedUser authenticated = AuthenticatedUser.from(user);
        sessionContext.start(authenticated);
        return authenticated;
    }

    @Override
    public void logout() {
        sessionContext.clear();
    }
}
