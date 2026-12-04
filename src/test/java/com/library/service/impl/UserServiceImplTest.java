package com.library.service.impl;

import com.library.domain.enums.Role;
import com.library.domain.exception.AuthenticationException;
import com.library.domain.exception.AuthorizationException;
import com.library.domain.exception.BusinessRuleException;
import com.library.domain.exception.NotFoundException;
import com.library.domain.exception.ValidationException;
import com.library.domain.model.User;
import com.library.repository.TransactionManager;
import com.library.repository.UserRepository;
import com.library.security.AuthenticatedUser;
import com.library.security.Authorizer;
import com.library.security.BCryptPasswordHasher;
import com.library.security.PasswordHasher;
import com.library.security.SessionContext;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;
import java.util.function.Supplier;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserServiceImplTest {

    private final PasswordHasher hasher = new BCryptPasswordHasher(4);
    private final SessionContext session = new SessionContext();

    @Mock
    private UserRepository userRepository;

    @Mock
    private TransactionManager transactionManager;

    private UserServiceImpl service;

    @BeforeEach
    void setUp() {
        lenient().when(transactionManager.inTransaction(any())).thenAnswer(inv -> {
            Supplier<?> work = inv.getArgument(0);
            return work.get();
        });
        lenient().doAnswer(inv -> {
            Runnable work = inv.getArgument(0);
            work.run();
            return null;
        }).when(transactionManager).runInTransaction(any());
        lenient().when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));
        service = new UserServiceImpl(userRepository, hasher, new Authorizer(session), session, transactionManager);
    }

    private void loginAs(long id, Role role) {
        session.start(new AuthenticatedUser(id, "kullanici" + id, "Kullanıcı " + id, role));
    }

    private User storedUser(long id, Role role, boolean active) {
        User user = new User("kullanici" + id, hasher.hash("Eski12345"), "Kullanıcı " + id, role);
        user.setId(id);
        user.setActive(active);
        return user;
    }

    @Test
    void createUser_asAdmin_savesHashedUser() {
        loginAs(1L, Role.ADMIN);
        when(userRepository.existsByUsername("yeni")).thenReturn(false);

        User created = service.createUser("Yeni", "Guclu12345", "Yeni Kişi", Role.LIBRARIAN);

        assertThat(created.getUsername()).isEqualTo("yeni");
        assertThat(created.getPasswordHash()).isNotEqualTo("Guclu12345");
        assertThat(hasher.matches("Guclu12345", created.getPasswordHash())).isTrue();
    }

    @Test
    void createUser_asLibrarian_isForbidden() {
        loginAs(2L, Role.LIBRARIAN);

        assertThatThrownBy(() -> service.createUser("yeni", "Guclu12345", "Yeni", Role.MEMBER))
                .isInstanceOf(AuthorizationException.class);
        verify(userRepository, never()).save(any());
    }

    @Test
    void createUser_withoutSession_throwsAuthenticationException() {
        assertThatThrownBy(() -> service.createUser("yeni", "Guclu12345", "Yeni", Role.MEMBER))
                .isInstanceOf(AuthenticationException.class);
    }

    @Test
    void createUser_weakPassword_throwsValidationException() {
        loginAs(1L, Role.ADMIN);

        assertThatThrownBy(() -> service.createUser("yeni", "kisa", "Yeni", Role.MEMBER))
                .isInstanceOf(ValidationException.class);
    }

    @Test
    void createUser_duplicateUsername_throwsBusinessRuleException() {
        loginAs(1L, Role.ADMIN);
        when(userRepository.existsByUsername("var")).thenReturn(true);

        assertThatThrownBy(() -> service.createUser("var", "Guclu12345", "Var", Role.MEMBER))
                .isInstanceOf(BusinessRuleException.class);
        verify(userRepository, never()).save(any());
    }

    @Test
    void changeOwnPassword_correctCurrent_storesNewHash() {
        loginAs(5L, Role.MEMBER);
        User user = storedUser(5L, Role.MEMBER, true);
        when(userRepository.findById(5L)).thenReturn(Optional.of(user));

        service.changeOwnPassword("Eski12345", "Yeni12345");

        assertThat(hasher.matches("Yeni12345", user.getPasswordHash())).isTrue();
        verify(userRepository).save(user);
    }

    @Test
    void changeOwnPassword_wrongCurrent_isRejected() {
        loginAs(5L, Role.MEMBER);
        User user = storedUser(5L, Role.MEMBER, true);
        when(userRepository.findById(5L)).thenReturn(Optional.of(user));

        assertThatThrownBy(() -> service.changeOwnPassword("Yanlis12345", "Yeni12345"))
                .isInstanceOf(BusinessRuleException.class);
        verify(userRepository, never()).save(any());
    }

    @Test
    void resetPassword_asAdmin_replacesHash_andMemberIsForbidden() {
        User target = storedUser(9L, Role.MEMBER, true);
        when(userRepository.findById(9L)).thenReturn(Optional.of(target));

        loginAs(1L, Role.ADMIN);
        service.resetPassword(9L, "Sifirla12345");
        assertThat(hasher.matches("Sifirla12345", target.getPasswordHash())).isTrue();

        loginAs(9L, Role.MEMBER);
        assertThatThrownBy(() -> service.resetPassword(9L, "Baska12345"))
                .isInstanceOf(AuthorizationException.class);
    }

    @Test
    void resetPassword_unknownUser_throwsNotFoundException() {
        loginAs(1L, Role.ADMIN);
        when(userRepository.findById(404L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.resetPassword(404L, "Sifirla12345"))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void changeRole_lastActiveAdmin_isProtected() {
        loginAs(1L, Role.ADMIN);
        User onlyAdmin = storedUser(1L, Role.ADMIN, true);
        when(userRepository.findById(1L)).thenReturn(Optional.of(onlyAdmin));
        when(userRepository.countActiveByRole(Role.ADMIN)).thenReturn(1L);

        assertThatThrownBy(() -> service.changeRole(1L, Role.LIBRARIAN))
                .isInstanceOf(BusinessRuleException.class);
        verify(userRepository, never()).save(any());
    }

    @Test
    void changeRole_adminWithAnotherActiveAdmin_isAllowed() {
        loginAs(1L, Role.ADMIN);
        User admin = storedUser(2L, Role.ADMIN, true);
        when(userRepository.findById(2L)).thenReturn(Optional.of(admin));
        when(userRepository.countActiveByRole(Role.ADMIN)).thenReturn(2L);

        User updated = service.changeRole(2L, Role.LIBRARIAN);

        assertThat(updated.getRole()).isEqualTo(Role.LIBRARIAN);
    }

    @Test
    void setActive_selfDeactivation_isRejected() {
        loginAs(1L, Role.ADMIN);
        when(userRepository.findById(1L)).thenReturn(Optional.of(storedUser(1L, Role.ADMIN, true)));

        assertThatThrownBy(() -> service.setActive(1L, false)).isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void setActive_lastActiveAdmin_isProtected() {
        loginAs(1L, Role.ADMIN);
        when(userRepository.findById(2L)).thenReturn(Optional.of(storedUser(2L, Role.ADMIN, true)));
        when(userRepository.countActiveByRole(Role.ADMIN)).thenReturn(1L);

        assertThatThrownBy(() -> service.setActive(2L, false)).isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void setActive_deactivateLibrarianAndReactivate_works() {
        loginAs(1L, Role.ADMIN);
        User librarian = storedUser(3L, Role.LIBRARIAN, true);
        when(userRepository.findById(3L)).thenReturn(Optional.of(librarian));

        assertThat(service.setActive(3L, false).isActive()).isFalse();
        assertThat(service.setActive(3L, true).isActive()).isTrue();
    }

    @Test
    void listAll_requiresAdmin() {
        loginAs(2L, Role.LIBRARIAN);
        assertThatThrownBy(service::listAll).isInstanceOf(AuthorizationException.class);
    }
}
