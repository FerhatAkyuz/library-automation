package com.library.service.impl;

import com.library.domain.enums.Role;
import com.library.domain.exception.ValidationException;
import com.library.domain.model.User;
import com.library.repository.UserRepository;
import com.library.security.BCryptPasswordHasher;
import com.library.security.PasswordHasher;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class InitialAdminInitializerTest {

    private final PasswordHasher hasher = new BCryptPasswordHasher(4);

    @Mock
    private UserRepository userRepository;

    @Test
    void ensureInitialAdmin_emptySystem_createsHashedAdmin() {
        when(userRepository.count()).thenReturn(0L);
        InitialAdminInitializer initializer = new InitialAdminInitializer(userRepository, hasher);

        boolean created = initializer.ensureInitialAdmin("Baslangic2026");

        assertThat(created).isTrue();
        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(captor.capture());
        User saved = captor.getValue();
        assertThat(saved.getUsername()).isEqualTo("admin");
        assertThat(saved.getRole()).isEqualTo(Role.ADMIN);
        assertThat(saved.getPasswordHash()).isNotEqualTo("Baslangic2026");
        assertThat(hasher.matches("Baslangic2026", saved.getPasswordHash())).isTrue();
    }

    @Test
    void ensureInitialAdmin_usersExist_doesNothing() {
        when(userRepository.count()).thenReturn(3L);

        boolean created = new InitialAdminInitializer(userRepository, hasher).ensureInitialAdmin(null);

        assertThat(created).isFalse();
        verify(userRepository, never()).save(any());
    }

    @Test
    void ensureInitialAdmin_emptySystemWithWeakOrMissingPassword_throwsValidationException() {
        when(userRepository.count()).thenReturn(0L);
        InitialAdminInitializer initializer = new InitialAdminInitializer(userRepository, hasher);

        assertThatThrownBy(() -> initializer.ensureInitialAdmin(null)).isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> initializer.ensureInitialAdmin("zayif")).isInstanceOf(ValidationException.class);
        verify(userRepository, never()).save(any());
    }
}
