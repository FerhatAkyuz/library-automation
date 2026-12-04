package com.library.ui;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class BadgeStylesTest {

    @Test
    void unknownOrNullIsNeutral() {
        assertThat(BadgeStyles.styleFor("Pasif")).isEqualTo("badge-neutral");
        assertThat(BadgeStyles.styleFor(null)).isEqualTo("badge-neutral");
    }
}
