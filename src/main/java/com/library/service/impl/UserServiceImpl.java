package com.library.service.impl;

import com.library.domain.enums.Role;
import com.library.domain.exception.BusinessRuleException;
import com.library.domain.exception.NotFoundException;
import com.library.domain.model.User;
import com.library.repository.TransactionManager;
import com.library.repository.UserRepository;
import com.library.security.AuthenticatedUser;
import com.library.security.Authorizer;
import com.library.security.PasswordHasher;
import com.library.security.PasswordPolicy;
import com.library.security.SessionContext;
import com.library.service.UserService;

import java.util.List;
import java.util.Objects;

/**
 * {@link UserService} uygulaması. Her yönetim işlemi önce yetkiyi denetler, sonra tek transaction
 * içinde çalışır.
 */
public final class UserServiceImpl implements UserService {

    private static final String LABEL = "Kullanıcı";

    private final UserRepository userRepository;
    private final PasswordHasher passwordHasher;
    private final Authorizer authorizer;
    private final SessionContext sessionContext;
    private final TransactionManager transactionManager;

    public UserServiceImpl(UserRepository userRepository,
                           PasswordHasher passwordHasher,
                           Authorizer authorizer,
                           SessionContext sessionContext,
                           TransactionManager transactionManager) {
        this.userRepository = Objects.requireNonNull(userRepository, "userRepository");
        this.passwordHasher = Objects.requireNonNull(passwordHasher, "passwordHasher");
        this.authorizer = Objects.requireNonNull(authorizer, "authorizer");
        this.sessionContext = Objects.requireNonNull(sessionContext, "sessionContext");
        this.transactionManager = Objects.requireNonNull(transactionManager, "transactionManager");
    }

    @Override
    public User createUser(String username, String rawPassword, String fullName, Role role) {
        authorizer.requireAdmin();
        PasswordPolicy.validate(rawPassword);
        User draft = new User(username, passwordHasher.hash(rawPassword), fullName, role);

        return transactionManager.inTransaction(() -> {
            if (userRepository.existsByUsername(draft.getUsername())) {
                throw new BusinessRuleException("Bu kullanıcı adı zaten kullanılıyor: " + draft.getUsername());
            }
            return userRepository.save(draft);
        });
    }

    @Override
    public void changeOwnPassword(String currentPassword, String newPassword) {
        AuthenticatedUser me = sessionContext.requireCurrent();
        PasswordPolicy.validate(newPassword);

        transactionManager.runInTransaction(() -> {
            User user = load(me.id());
            if (!passwordHasher.matches(currentPassword, user.getPasswordHash())) {
                throw new BusinessRuleException("Mevcut şifre hatalı.");
            }
            user.setPasswordHash(passwordHasher.hash(newPassword));
            userRepository.save(user);
        });
    }

    @Override
    public void resetPassword(Long userId, String newPassword) {
        authorizer.requireAdmin();
        Objects.requireNonNull(userId, "userId");
        PasswordPolicy.validate(newPassword);

        transactionManager.runInTransaction(() -> {
            User user = load(userId);
            user.setPasswordHash(passwordHasher.hash(newPassword));
            userRepository.save(user);
        });
    }

    @Override
    public User changeRole(Long userId, Role newRole) {
        authorizer.requireAdmin();
        Objects.requireNonNull(userId, "userId");
        Objects.requireNonNull(newRole, "newRole");

        return transactionManager.inTransaction(() -> {
            User user = load(userId);
            if (user.getRole() == Role.ADMIN && newRole != Role.ADMIN) {
                guardLastActiveAdmin(user);
            }
            user.setRole(newRole);
            return userRepository.save(user);
        });
    }

    @Override
    public User setActive(Long userId, boolean active) {
        AuthenticatedUser me = authorizer.requireAdmin();
        Objects.requireNonNull(userId, "userId");

        return transactionManager.inTransaction(() -> {
            User user = load(userId);
            if (!active) {
                if (me.id().equals(userId)) {
                    throw new BusinessRuleException("Kendi hesabınızı pasifleştiremezsiniz.");
                }
                guardLastActiveAdmin(user);
            }
            user.setActive(active);
            return userRepository.save(user);
        });
    }

    @Override
    public List<User> listAll() {
        authorizer.requireAdmin();
        return userRepository.findAll();
    }

    private User load(Long userId) {
        return userRepository.findById(userId).orElseThrow(() -> new NotFoundException(LABEL, userId));
    }

    /** Hedef aktif bir yöneticiyse ve tek aktif yönetici oymuşsa işlemi reddeder. */
    private void guardLastActiveAdmin(User target) {
        if (target.getRole() == Role.ADMIN && target.isActive()
                && userRepository.countActiveByRole(Role.ADMIN) <= 1) {
            throw new BusinessRuleException("Sistemdeki son aktif yönetici değiştirilemez.");
        }
    }
}
