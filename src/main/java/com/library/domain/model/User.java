package com.library.domain.model;

import com.library.domain.enums.Role;
import com.library.domain.exception.ValidationException;
import com.library.util.Validation;

import java.util.Locale;
import java.util.Objects;
import java.util.regex.Pattern;

/**
 * Sisteme giriş yapan personel veya üye hesabı.
 *
 * <p><b>Güvenlik:</b> Bu sınıf düz şifre <b>asla</b> tutmaz; yalnızca şifrenin hash değerini
 * ({@code password_hash}) taşır. Hash üretimi ve doğrulaması domain'in değil, ayrı bir servisin
 * ({@code PasswordHasher}) işidir. {@link #toString()} hash'i yazdırmaz.</p>
 *
 * <p><b>Kullanıcı adı:</b> küçük harfe çevrilerek saklanır; yalnızca harf, rakam, nokta,
 * alt çizgi ve tire içerebilir ({@value #USERNAME_MIN_LENGTH}-{@value #USERNAME_MAX_LENGTH} karakter).</p>
 */
public final class User extends BaseEntity {

    public static final int USERNAME_MIN_LENGTH = 3;
    public static final int USERNAME_MAX_LENGTH = 50;
    public static final int PASSWORD_HASH_MAX_LENGTH = 100;
    public static final int FULL_NAME_MAX_LENGTH = 100;

    private static final Pattern USERNAME_PATTERN = Pattern.compile("[a-z0-9._-]+");

    private String username;
    private String passwordHash;
    private String fullName;
    private Role role = Role.LIBRARIAN;
    private boolean active = true;

    /** Veritabanı satırından nesne üretirken kullanılır. */
    public User() {
        super();
    }

    /**
     * @param username     kullanıcı adı
     * @param passwordHash şifrenin hash değeri (düz şifre değil)
     * @param fullName     ad soyad
     * @param role         yetki rolü
     */
    public User(String username, String passwordHash, String fullName, Role role) {
        super();
        setUsername(username);
        setPasswordHash(passwordHash);
        setFullName(fullName);
        setRole(role);
        this.active = true;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        String normalized = Validation.requireText(username, "Kullanıcı adı", USERNAME_MAX_LENGTH)
                .toLowerCase(Locale.ROOT);
        if (normalized.length() < USERNAME_MIN_LENGTH) {
            throw new ValidationException("Kullanıcı adı",
                    "Kullanıcı adı en az " + USERNAME_MIN_LENGTH + " karakter olmalıdır.");
        }
        if (!USERNAME_PATTERN.matcher(normalized).matches()) {
            throw new ValidationException("Kullanıcı adı",
                    "Kullanıcı adı yalnızca harf, rakam, nokta, alt çizgi ve tire içerebilir.");
        }
        this.username = normalized;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public void setPasswordHash(String passwordHash) {
        this.passwordHash = Validation.requireText(passwordHash, "Şifre özeti", PASSWORD_HASH_MAX_LENGTH);
    }

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        this.fullName = Validation.requireText(fullName, "Ad soyad", FULL_NAME_MAX_LENGTH);
    }

    public Role getRole() {
        return role;
    }

    public void setRole(Role role) {
        this.role = Objects.requireNonNull(role, "Rol boş olamaz.");
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    /** Hash gibi hassas alanlar bilinçli olarak yazdırılmaz. */
    @Override
    public String toString() {
        return "User{id=" + getId() + ", username=" + username + ", role=" + role + ", active=" + active + "}";
    }
}
