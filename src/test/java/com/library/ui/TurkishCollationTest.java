package com.library.ui;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class TurkishCollationTest {

    @Test
    void ordersTurkishLettersCorrectly() {
        List<String> words = new ArrayList<>(List.of("şiir", "çilek", "zeytin", "cam", "ışık", "izmir", "ağaç", "dut"));

        words.sort(TurkishCollation.comparator());

        assertThat(words).containsExactly("ağaç", "cam", "çilek", "dut", "ışık", "izmir", "şiir", "zeytin");
    }

    @Test
    void ignoresCaseAndHandlesNull() {
        assertThat(TurkishCollation.comparator().compare("Cam", "cam")).isZero();
        assertThat(TurkishCollation.comparator().compare(null, "")).isZero();
    }
}
