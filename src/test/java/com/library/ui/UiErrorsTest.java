package com.library.ui;

import com.library.domain.exception.AuthenticationException;
import com.library.domain.exception.BusinessRuleException;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class UiErrorsTest {

    @Test
    void messageFor_appException_returnsItsOwnMessage() {
        assertThat(UiErrors.messageFor(new BusinessRuleException("Üye pasif.")))
                .isEqualTo("Üye pasif.");
        assertThat(UiErrors.messageFor(new AuthenticationException("Kullanıcı adı veya şifre hatalı.")))
                .isEqualTo("Kullanıcı adı veya şifre hatalı.");
    }

    @Test
    void messageFor_unexpectedException_hidesInternalDetails() {
        String message = UiErrors.messageFor(new NullPointerException("secret internal detail"));

        assertThat(message).isEqualTo(UiErrors.GENERIC_MESSAGE).doesNotContain("secret");
    }

    @Test
    void startupMessage_configurationError_isShownAsIs() {
        IllegalStateException failure = new IllegalStateException("İlk kurulum: LIBRARY_ADMIN_PASSWORD verilmelidir.");

        assertThat(UiErrors.startupMessage(failure)).isEqualTo(failure.getMessage());
    }

    @Test
    void startupMessage_otherFailure_givesActionableHint() {
        String message = UiErrors.startupMessage(new RuntimeException("jdbc: connection refused"));

        assertThat(message).contains("docker compose up -d").doesNotContain("jdbc");
    }
}
