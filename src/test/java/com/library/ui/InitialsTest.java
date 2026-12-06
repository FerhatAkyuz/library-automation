package com.library.ui;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class InitialsTest {

    @Test
    void usesFirstAndLastWord() {
        assertThat(Initials.of("Ferhat Ali Akyüz")).isEqualTo("FA");
        assertThat(Initials.of("  zeynep  kaya ")).isEqualTo("ZK");
    }

    @Test
    void handlesTurkishDottedI() {
        assertThat(Initials.of("ismail işık")).isEqualTo("İİ");
    }

    @Test
    void singleWordAndEmpty() {
        assertThat(Initials.of("Admin")).isEqualTo("A");
        assertThat(Initials.of(" ")).isEqualTo("?");
        assertThat(Initials.of(null)).isEqualTo("?");
    }
}
