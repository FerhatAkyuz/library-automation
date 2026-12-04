package com.library.service.impl;

import com.library.domain.enums.Role;
import com.library.domain.exception.AuthenticationException;
import com.library.domain.model.User;
import com.library.repository.UserRepository;
import com.library.security.AuthenticatedUser;
import com.library.security.BCryptPasswordHasher;
import com.library.security.LoginAttemptLimiter;
import com.library.security.PasswordHasher;
import com.library.security.SessionContext;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.Duration;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthServiceImplTest {

    private final PasswordHasher hasher = new BCryptPasswordHasher(4);
    private final SessionContext session = new SessionContext();

    @Mock
    private UserRepository userRepository;

    private AuthServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new AuthServiceImpl(userRepository, hasher, session);
    }

    private User user(boolean active) {
        User user = new User("ayse", hasher.hash("Sifre1234"), "Ayşe Demir", Role.LIBRARIAN);
        user.setId(7L);
        user.setActive(active);
        return user;
    }

    @Test
    void login_validCredentials_startsSession() {
        when(userRepository.findByUsername("Ayse")).thenReturn(Optional.of(user(true)));

        AuthenticatedUser result = service.login("Ayse", "Sifre1234");

        assertThat(result.id()).isEqualTo(7L);
        assertThat(result.role()).isEqualTo(Role.LIBRARIAN);
        assertThat(session.requireCurrent()).isEqualTo(result);
    }

    @Test
    void login_wrongPassword_throwsGenericErrorAndNoSession() {
        when(userRepository.findByUsername("ayse")).thenReturn(Optional.of(user(true)));

        assertThatThrownBy(() -> service.login("ayse", "Yanlis1234"))
                .isInstanceOf(AuthenticationException.class)
                .hasMessage(AuthServiceImpl.INVALID_CREDENTIALS);
        assertThat(session.current()).isEmpty();
    }

    @Test
    void login_unknownUser_givesSameMessageAsWrongPassword() {
        when(userRepository.findByUsername("yok")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.login("yok", "Sifre1234"))
                .isInstanceOf(AuthenticationException.class)
                .hasMessage(AuthServiceImpl.INVALID_CREDENTIALS);
    }

    @Test
    void login_blankOrNullInput_isRejectedWithoutRepositoryLookup() {
        assertThatThrownBy(() -> service.login(null, "Sifre1234")).isInstanceOf(AuthenticationException.class);
        assertThatThrownBy(() -> service.login("  ", "Sifre1234")).isInstanceOf(AuthenticationException.class);
    }

    @Test
    void login_nullPassword_isRejected() {
        when(userRepository.findByUsername("ayse")).thenReturn(Optional.of(user(true)));

        assertThatThrownBy(() -> service.login("ayse", null)).isInstanceOf(AuthenticationException.class);
    }

    @Test
    void login_inactiveAccountWithCorrectPassword_isRejected() {
        when(userRepository.findByUsername("ayse")).thenReturn(Optional.of(user(false)));

        assertThatThrownBy(() -> service.login("ayse", "Sifre1234"))
                .isInstanceOf(AuthenticationException.class)
                .hasMessage(AuthServiceImpl.INACTIVE_ACCOUNT);
        assertThat(session.current()).isEmpty();
    }

    @Test
    void logout_clearsSession() {
        when(userRepository.findByUsername("ayse")).thenReturn(Optional.of(user(true)));
        service.login("ayse", "Sifre1234");

        service.logout();

        assertThat(session.current()).isEmpty();
    }

    @Test
    void login_tooManyFailures_locksEvenWithCorrectPassword() {
        AuthServiceImpl limited = new AuthServiceImpl(userRepository, hasher, session,
                new LoginAttemptLimiter(Clock.systemUTC(), 2, Duration.ofMinutes(5)));
        when(userRepository.findByUsername("ayse")).thenReturn(Optional.of(user(true)));

        assertThatThrownBy(() -> limited.login("ayse", "Yanlis1234")).isInstanceOf(AuthenticationException.class);
        assertThatThrownBy(() -> limited.login("ayse", "Yanlis1234")).isInstanceOf(AuthenticationException.class);

        assertThatThrownBy(() -> limited.login("ayse", "Sifre1234"))
                .isInstanceOf(AuthenticationException.class)
                .hasMessageContaining("Çok fazla hatalı deneme");
        assertThat(session.current()).isEmpty();
    }
}
