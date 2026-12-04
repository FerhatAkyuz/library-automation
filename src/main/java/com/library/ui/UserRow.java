package com.library.ui;

import com.library.domain.enums.Role;
import com.library.domain.model.User;

import java.util.Objects;

/**
 * Kullanıcı tablosunda bir satır; {@link User} varlığını ekranda gösterilecek metinlere çevirir.
 * Şifre özeti (hash) hiçbir zaman ekrana taşınmaz.
 */
final class UserRow {

    private final User user;

    UserRow(User user) {
        this.user = Objects.requireNonNull(user, "user");
    }

    User user() {
        return user;
    }

    Long id() {
        return user.getId();
    }

    String username() {
        return user.getUsername();
    }

    String fullName() {
        return user.getFullName();
    }

    Role role() {
        return user.getRole();
    }

    String roleText() {
        return user.getRole().getDisplayName();
    }

    boolean active() {
        return user.isActive();
    }

    String statusText() {
        return user.isActive() ? "Aktif" : "Pasif";
    }
}
