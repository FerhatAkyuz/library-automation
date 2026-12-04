package com.library.ui;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class BadgeStylesTest {

    @Test
    void copyStatusesHaveStyles() {
        assertThat(BadgeStyles.styleFor("Müsait")).isEqualTo("badge-success");
        assertThat(BadgeStyles.styleFor("Kayıp")).isEqualTo("badge-danger");
        assertThat(BadgeStyles.styleFor("Hasarlı")).isEqualTo("badge-warning");
        assertThat(BadgeStyles.styleFor("Rezerve")).isEqualTo("badge-info");
    }

    @Test
    void unknownOrNullIsNeutral() {
        assertThat(BadgeStyles.styleFor("Pasif")).isEqualTo("badge-neutral");
        assertThat(BadgeStyles.styleFor(null)).isEqualTo("badge-neutral");
    }
}
