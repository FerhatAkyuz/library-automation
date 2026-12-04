package com.library.ui;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class CoverPaletteTest {

    @Test
    void sameKeyGivesSameColors() {
        assertThat(CoverPalette.colorsFor("Rus Edebiyatı")).containsExactly(CoverPalette.colorsFor(" Rus Edebiyatı "));
    }

    @Test
    void alwaysReturnsTwoHexColors_evenForNullOrEmpty() {
        for (String key : new String[] {null, "", "Felsefe", "Modern Klasikler"}) {
            String[] pair = CoverPalette.colorsFor(key);
            assertThat(pair).hasSize(2);
            assertThat(pair[0]).matches("#[0-9a-f]{6}");
            assertThat(pair[1]).matches("#[0-9a-f]{6}");
        }
    }
}
