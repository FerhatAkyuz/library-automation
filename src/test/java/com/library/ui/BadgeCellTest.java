package com.library.ui;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/** Bilinen durum metinlerinin rozet stillerine eşlenmesi (JavaFX gerektirmez). */
class BadgeCellTest {

    @Test
    void mapsKnownStatusesToStyles() {
        assertThat(BadgeStyles.styleFor("Aktif")).isEqualTo("badge-success");
        assertThat(BadgeStyles.styleFor("Ödünçte")).isEqualTo("badge-warning");
        assertThat(BadgeStyles.styleFor("İade edildi")).isEqualTo("badge-info");
        assertThat(BadgeStyles.styleFor("Gecikmiş (3 gün)")).isEqualTo("badge-danger");
    }
}
