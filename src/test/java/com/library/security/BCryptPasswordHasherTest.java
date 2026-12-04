package com.library.security;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class BCryptPasswordHasherTest {

    private final BCryptPasswordHasher hasher = new BCryptPasswordHasher(4);

    @Test
    void hash_producesBcryptStringThatFitsColumn() {
        String hash = hasher.hash("Sifre1234");

        assertThat(hash).startsWith("$2a$04$").hasSize(60);
        assertThat(hash.length()).isLessThanOrEqualTo(100);
    }

    @Test
    void hash_isSaltedSoSamePasswordGivesDifferentHashes() {
        assertThat(hasher.hash("Sifre1234")).isNotEqualTo(hasher.hash("Sifre1234"));
    }

    @Test
    void matches_correctPassword_returnsTrue() {
        assertThat(hasher.matches("Sifre1234", hasher.hash("Sifre1234"))).isTrue();
    }

    @Test
    void matches_wrongPassword_returnsFalse() {
        assertThat(hasher.matches("Yanlis1234", hasher.hash("Sifre1234"))).isFalse();
    }

    @Test
    void matches_nullOrMalformedInput_returnsFalse() {
        assertThat(hasher.matches(null, hasher.hash("Sifre1234"))).isFalse();
        assertThat(hasher.matches("Sifre1234", null)).isFalse();
        assertThat(hasher.matches("Sifre1234", "bu-bir-hash-degil")).isFalse();
    }

    @Test
    void constructor_invalidCost_throws() {
        assertThatThrownBy(() -> new BCryptPasswordHasher(3)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new BCryptPasswordHasher(32)).isInstanceOf(IllegalArgumentException.class);
    }
}
