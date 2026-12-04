package com.library.security;

import at.favre.lib.crypto.bcrypt.BCrypt;

import java.util.Objects;

/**
 * {@link PasswordHasher}'ın BCrypt uygulaması ({@code $2a$} biçimi, 60 karakter).
 *
 * <p><b>Maliyet (cost):</b> her +1 işlem süresini ikiye katlar. Üretimde {@value #DEFAULT_COST}
 * kullanılır; testler hız için daha düşük bir değer verir.</p>
 */
public final class BCryptPasswordHasher implements PasswordHasher {

    public static final int DEFAULT_COST = 12;
    private static final int MIN_COST = 4;
    private static final int MAX_COST = 31;

    private final int cost;

    public BCryptPasswordHasher() {
        this(DEFAULT_COST);
    }

    public BCryptPasswordHasher(int cost) {
        if (cost < MIN_COST || cost > MAX_COST) {
            throw new IllegalArgumentException("BCrypt maliyeti " + MIN_COST + "-" + MAX_COST + " olmalı: " + cost);
        }
        this.cost = cost;
    }

    @Override
    public String hash(String rawPassword) {
        Objects.requireNonNull(rawPassword, "rawPassword");
        return BCrypt.withDefaults().hashToString(cost, rawPassword.toCharArray());
    }

    @Override
    public boolean matches(String rawPassword, String passwordHash) {
        if (rawPassword == null || passwordHash == null) {
            return false;
        }
        try {
            return BCrypt.verifyer().verify(rawPassword.toCharArray(), passwordHash).verified;
        } catch (RuntimeException malformedHash) {
            return false;
        }
    }
}
