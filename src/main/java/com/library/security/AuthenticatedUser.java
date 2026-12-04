package com.library.security;

import com.library.domain.enums.Role;
import com.library.domain.model.User;

import java.util.Objects;

/**
 * Oturumdaki kullanıcının değişmez özeti. Şifre hash'i dahil hassas alanları taşımaz.
 *
 * @param id       kullanıcı kimliği
 * @param username kullanıcı adı
 * @param fullName ad soyad
 * @param role     yetki rolü
 */
public record AuthenticatedUser(Long id, String username, String fullName, Role role) {

    public AuthenticatedUser {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(username, "username");
        Objects.requireNonNull(fullName, "fullName");
        Objects.requireNonNull(role, "role");
    }

    /**
     * @param user kayıtlı kullanıcı
     * @return kullanıcının oturum özeti
     */
    public static AuthenticatedUser from(User user) {
        return new AuthenticatedUser(user.getId(), user.getUsername(), user.getFullName(), user.getRole());
    }

    /**
     * @return kullanıcı kütüphane personeliyse {@code true}
     */
    public boolean isStaff() {
        return role.isStaff();
    }
}
