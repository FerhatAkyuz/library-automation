package com.library.service.impl;

import com.library.domain.exception.AuthenticationException;
import com.library.domain.model.User;
import com.library.repository.UserRepository;
import com.library.security.AuthenticatedUser;
import com.library.security.LoginAttemptLimiter;
import com.library.security.PasswordHasher;
import com.library.security.SessionContext;
import com.library.service.AuthService;

import java.time.Duration;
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
 *   <li>Art arda hatalı denemelerde kullanıcı adı geçici olarak kilitlenir ({@link LoginAttemptLimiter}).</li>
 * </ul>
 */
public final class AuthServiceImpl implements AuthService {

    static final String INVALID_CREDENTIALS = "Kullanıcı adı veya şifre hatalı.";
    static final String INACTIVE_ACCOUNT = "Hesap pasif durumda; yöneticiyle iletişime geçin.";

    private final UserRepository userRepository;
    private final PasswordHasher passwordHasher;
    private final SessionContext sessionContext;
    private final String dummyHash;
    private final LoginAttemptLimiter limiter;

    public AuthServiceImpl(UserRepository userRepository,
                           PasswordHasher passwordHasher,
                           SessionContext sessionContext) {
        this(userRepository, passwordHasher, sessionContext, LoginAttemptLimiter.withDefaults());
    }

    public AuthServiceImpl(UserRepository userRepository,
                           PasswordHasher passwordHasher,
                           SessionContext sessionContext,
                           LoginAttemptLimiter limiter) {
        this.limiter = Objects.requireNonNull(limiter, "limiter");
        this.userRepository = Objects.requireNonNull(userRepository, "userRepository");
        this.passwordHasher = Objects.requireNonNull(passwordHasher, "passwordHasher");
        this.sessionContext = Objects.requireNonNull(sessionContext, "sessionContext");
        this.dummyHash = passwordHasher.hash("zamanlama-korumasi-1");
    }

    @Override
    public AuthenticatedUser login(String username, String password) {
        Duration locked = limiter.remainingLock(username);
        if (!locked.isZero()) {
            long minutes = Math.max(1, (locked.getSeconds() + 59) / 60);
            throw new AuthenticationException(
                    "Çok fazla hatalı deneme. Yaklaşık " + minutes + " dakika sonra tekrar deneyin.");
        }
        Optional<User> found = (username == null || username.isBlank())
                ? Optional.empty()
                : userRepository.findByUsername(username);

        if (found.isEmpty()) {
            passwordHasher.matches(password, dummyHash);
            limiter.recordFailure(username);
            throw new AuthenticationException(INVALID_CREDENTIALS);
        }

        User user = found.get();
        if (!passwordHasher.matches(password, user.getPasswordHash())) {
            limiter.recordFailure(username);
            throw new AuthenticationException(INVALID_CREDENTIALS);
        }
        if (!user.isActive()) {
            throw new AuthenticationException(INACTIVE_ACCOUNT);
        }

        limiter.recordSuccess(username);
        AuthenticatedUser authenticated = AuthenticatedUser.from(user);
        sessionContext.start(authenticated);
        return authenticated;
    }

    @Override
    public void logout() {
        sessionContext.clear();
    }
}
