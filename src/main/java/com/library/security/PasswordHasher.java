package com.library.security;

/**
 * Şifre hash'leme sözleşmesi. Algoritma (şu an BCrypt) bu arayüzün arkasında saklanır;
 * servisler yalnızca arayüzü bilir ve testlerde sahte uygulama verilebilir.
 */
public interface PasswordHasher {

    /**
     * @param rawPassword düz şifre
     * @return tuzlu hash (her çağrıda farklı çıkar)
     */
    String hash(String rawPassword);

    /**
     * @param rawPassword  denenen düz şifre
     * @param passwordHash saklanan hash
     * @return şifre hash ile eşleşiyorsa {@code true}; biçimi bozuk hash için {@code false}
     */
    boolean matches(String rawPassword, String passwordHash);
}
