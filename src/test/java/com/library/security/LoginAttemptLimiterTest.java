package com.library.security;

import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class LoginAttemptLimiterTest {

    /** Elle ilerletilebilen saat. */
    private static final class MutableClock extends Clock {
        private Instant now = Instant.parse("2026-01-01T10:00:00Z");

        void advance(Duration duration) {
            now = now.plus(duration);
        }

        @Override
        public java.time.ZoneId getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(java.time.ZoneId zone) {
            return this;
        }

        @Override
        public Instant instant() {
            return now;
        }
    }

    @Test
    void locksAfterMaxFailures_andUnlocksAfterDuration() {
        MutableClock clock = new MutableClock();
        LoginAttemptLimiter limiter = new LoginAttemptLimiter(clock, 3, Duration.ofMinutes(5));

        limiter.recordFailure("ali");
        limiter.recordFailure("ali");
        assertThat(limiter.remainingLock("ali")).isEqualTo(Duration.ZERO);

        limiter.recordFailure("ali");
        assertThat(limiter.remainingLock("ali")).isEqualTo(Duration.ofMinutes(5));

        clock.advance(Duration.ofMinutes(5));
        assertThat(limiter.remainingLock("ali")).isEqualTo(Duration.ZERO);
    }

    @Test
    void successResetsCounter_andNamesAreCaseInsensitive() {
        LoginAttemptLimiter limiter = new LoginAttemptLimiter(new MutableClock(), 2, Duration.ofMinutes(1));

        limiter.recordFailure("Ali");
        limiter.recordSuccess("ali");
        limiter.recordFailure("ALI");

        assertThat(limiter.remainingLock("ali")).isEqualTo(Duration.ZERO);
    }

    @Test
    void otherUsersAreNotAffected() {
        LoginAttemptLimiter limiter = new LoginAttemptLimiter(new MutableClock(), 1, Duration.ofMinutes(1));

        limiter.recordFailure("ali");

        assertThat(limiter.remainingLock("veli")).isEqualTo(Duration.ZERO);
        assertThat(limiter.remainingLock("ali")).isNotEqualTo(Duration.ZERO);
    }

    @Test
    void rejectsInvalidMaxFailures() {
        assertThatThrownBy(() -> new LoginAttemptLimiter(Clock.systemUTC(), 0, Duration.ofMinutes(1)))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
