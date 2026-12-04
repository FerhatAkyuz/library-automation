package com.library.ui;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class CsvWriterTest {

    @Test
    void toCsv_writesHeaderAndRowsWithSemicolons() {
        String csv = CsvWriter.toCsv(List.of("Ad", "Yaş"), List.of(List.of("Ali", "20"), List.of("Veli", "21")));

        assertThat(csv).isEqualTo("Ad;Yaş\r\nAli;20\r\nVeli;21\r\n");
    }

    @Test
    void cell_quotesSeparatorsQuotesAndNewlines() {
        assertThat(CsvWriter.cell("a;b")).isEqualTo("\"a;b\"");
        assertThat(CsvWriter.cell("söyle \"merhaba\"")).isEqualTo("\"söyle \"\"merhaba\"\"\"");
        assertThat(CsvWriter.cell("satır1\nsatır2")).isEqualTo("\"satır1\nsatır2\"");
        assertThat(CsvWriter.cell(null)).isEmpty();
    }

    @Test
    void cell_neutralizesSpreadsheetFormulas() {
        assertThat(CsvWriter.cell("=1+1")).isEqualTo("'=1+1");
        assertThat(CsvWriter.cell("@SUM(A1)")).isEqualTo("'@SUM(A1)");
        assertThat(CsvWriter.cell("-5")).isEqualTo("'-5");
    }
}
