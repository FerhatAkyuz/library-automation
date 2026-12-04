package com.library.ui;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class BadgeCellTest {

    @Test
    void mapsKnownStatusesToStyles() {
        assertThat(BadgeCell.styleFor("Aktif")).isEqualTo("badge-success");
        assertThat(BadgeCell.styleFor("Ödünçte")).isEqualTo("badge-warning");
        assertThat(BadgeCell.styleFor("İade edildi")).isEqualTo("badge-info");
        assertThat(BadgeCell.styleFor("Gecikmiş (3 gün)")).isEqualTo("badge-danger");
    }

    @Test
    void unknownOrNullIsNeutral() {
        assertThat(BadgeCell.styleFor("Pasif")).isEqualTo("badge-neutral");
        assertThat(BadgeCell.styleFor(null)).isEqualTo("badge-neutral");
    }
}
