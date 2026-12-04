package com.library.ui;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class UiPreferencesTest {

    @Test
    void clamp_keepsValidValues() {
        assertThat(UiPreferences.clamp(1400, 1000)).isEqualTo(1400);
    }

    @Test
    void clamp_raisesTooSmallAndInvalidValues() {
        assertThat(UiPreferences.clamp(200, 1000)).isEqualTo(1000);
        assertThat(UiPreferences.clamp(Double.NaN, 650)).isEqualTo(650);
        assertThat(UiPreferences.clamp(Double.POSITIVE_INFINITY, 650)).isEqualTo(650);
    }
}
