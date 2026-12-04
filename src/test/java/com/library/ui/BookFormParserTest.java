package com.library.ui;

import com.library.domain.exception.ValidationException;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class BookFormParserTest {

    @Test
    void parseOptionalInt_blankOrNull_returnsNull() {
        assertThat(BookFormParser.parseOptionalInt(null, "Yıl")).isNull();
        assertThat(BookFormParser.parseOptionalInt("   ", "Yıl")).isNull();
    }

    @Test
    void parseOptionalInt_validNumber_isParsedAfterTrim() {
        assertThat(BookFormParser.parseOptionalInt(" 2008 ", "Yıl")).isEqualTo(2008);
    }

    @Test
    void parseOptionalInt_notANumber_throwsValidationException() {
        assertThatThrownBy(() -> BookFormParser.parseOptionalInt("abc", "Yayın yılı"))
                .isInstanceOf(ValidationException.class)
                .hasMessageContaining("Yayın yılı");
    }

    @Test
    void blankToNull_trimsAndNormalizesBlank() {
        assertThat(BookFormParser.blankToNull("  metin ")).isEqualTo("metin");
        assertThat(BookFormParser.blankToNull("  ")).isNull();
        assertThat(BookFormParser.blankToNull(null)).isNull();
    }
}
