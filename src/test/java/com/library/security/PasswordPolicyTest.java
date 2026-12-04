package com.library.security;

import com.library.domain.exception.ValidationException;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PasswordPolicyTest {

    @Test
    void validate_acceptsStrongPassword() {
        assertThatCode(() -> PasswordPolicy.validate("Kitap2026")).doesNotThrowAnyException();
    }

    @Test
    void validate_rejectsNullBlankAndShort() {
        assertThatThrownBy(() -> PasswordPolicy.validate(null)).isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> PasswordPolicy.validate("   ")).isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> PasswordPolicy.validate("abc12")).isInstanceOf(ValidationException.class);
    }

    @Test
    void validate_requiresLetterAndDigit() {
        assertThatThrownBy(() -> PasswordPolicy.validate("sadeceharfler")).isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> PasswordPolicy.validate("1234567890")).isInstanceOf(ValidationException.class);
    }

    @Test
    void validate_rejectsMoreThan72Bytes() {
        assertThatThrownBy(() -> PasswordPolicy.validate("a1".repeat(37))).isInstanceOf(ValidationException.class);
        assertThatCode(() -> PasswordPolicy.validate("a1".repeat(36))).doesNotThrowAnyException();
    }
}
