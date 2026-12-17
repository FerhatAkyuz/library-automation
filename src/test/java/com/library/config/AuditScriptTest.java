package com.library.config;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Docker gerektirmeyen hızlı kontrol: V2 betiği denetim tetikleyicilerini ve susturma anahtarını
 * içerir. (Gerçek davranış {@code AuditTrailIT} içinde sınanır.)
 */
class AuditScriptTest {

    private static String sql;

    @BeforeAll
    static void loadScript() throws IOException {
        try (InputStream in = AuditScriptTest.class.getResourceAsStream(
                "/db/migration/V2__audit_trail_and_indexes.sql")) {
            assertThat(in).as("V2 betiği classpath içinde bulunmalı").isNotNull();
            sql = new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    @Test
    void auditTriggersExistForLoansBooksAndMembers() {
        assertThat(sql).contains("CREATE TRIGGER trg_loans_audit")
                .contains("CREATE TRIGGER trg_books_audit")
                .contains("CREATE TRIGGER trg_members_audit");
    }

    @Test
    void auditCanBeSilencedWithSessionSetting() {
        assertThat(sql).contains("library.audit");
    }

    @Test
    void everyLoggedActionIsDeclared() {
        assertThat(sql).contains("'LOAN_CREATED'", "'LOAN_RENEWED'", "'LOAN_RETURNED'", "'LOAN_STATUS_CHANGED'",
                "'BOOK_CREATED'", "'BOOK_UPDATED'", "'BOOK_DELETED'", "'MEMBER_CREATED'",
                "'MEMBER_UPDATED'", "'MEMBER_ACTIVATED'", "'MEMBER_DEACTIVATED'");
    }
}
