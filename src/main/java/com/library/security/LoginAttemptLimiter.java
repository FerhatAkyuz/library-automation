package com.library.security;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Art arda hatalı giriş denemelerini sınırlar (kaba kuvvet saldırısına karşı).
 *
 * <p>Bir kullanıcı adı için {@code maxFailures} hatalı denemeden sonra {@code lockDuration} boyunca
 * giriş reddedilir. Sayım, kullanıcı adı sistemde olsun olmasın aynı şekilde tutulur; böylece kilit
 * davranışı hesabın var olup olmadığını belli etmez. Durum bellektedir (masaüstü uygulaması için
 * yeterlidir) ve başarılı girişte sıfırlanır.</p>
 */
public final class LoginAttemptLimiter {

    public static final int DEFAULT_MAX_FAILURES = 5;
    public static final Duration DEFAULT_LOCK_DURATION = Duration.ofMinutes(5);

    private record State(int failures, Instant lockedUntil) {
    }

    private final Clock clock;
    private final int maxFailures;
    private final Duration lockDuration;
    private final Map<String, State> states = new ConcurrentHashMap<>();

    public LoginAttemptLimiter(Clock clock, int maxFailures, Duration lockDuration) {
        this.clock = Objects.requireNonNull(clock, "clock");
        if (maxFailures < 1) {
            throw new IllegalArgumentException("maxFailures en az 1 olmalıdır.");
        }
        this.maxFailures = maxFailures;
        this.lockDuration = Objects.requireNonNull(lockDuration, "lockDuration");
    }

    /** Varsayılan ayarlarla (5 deneme, 5 dakika) sınırlayıcı. */
    public static LoginAttemptLimiter withDefaults() {
        return new LoginAttemptLimiter(Clock.systemUTC(), DEFAULT_MAX_FAILURES, DEFAULT_LOCK_DURATION);
    }

    /**
     * @param username kullanıcı adı
     * @return kilit sürüyorsa kalan süre; değilse {@link Duration#ZERO}
     */
    public Duration remainingLock(String username) {
        State state = states.get(key(username));
        if (state == null || state.lockedUntil() == null) {
            return Duration.ZERO;
        }
        Duration remaining = Duration.between(clock.instant(), state.lockedUntil());
        return remaining.isNegative() || remaining.isZero() ? Duration.ZERO : remaining;
    }

    /** Hatalı denemeyi kaydeder; sınıra ulaşılınca kilit başlar. */
    public void recordFailure(String username) {
        Instant now = clock.instant();
        states.compute(key(username), (name, current) -> {
            int failures = 1;
            if (current != null) {
                boolean lockExpired = current.lockedUntil() != null && !current.lockedUntil().isAfter(now);
                failures = lockExpired ? 1 : current.failures() + 1;
            }
            Instant lockedUntil = failures >= maxFailures ? now.plus(lockDuration) : null;
            return new State(failures, lockedUntil);
        });
    }

    /** Başarılı girişte sayacı sıfırlar. */
    public void recordSuccess(String username) {
        states.remove(key(username));
    }

    private static String key(String username) {
        return username == null ? "" : username.strip().toLowerCase(Locale.ROOT);
    }
}
