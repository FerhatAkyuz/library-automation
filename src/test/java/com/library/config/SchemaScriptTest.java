package com.library.config;

import com.library.domain.enums.CopyStatus;
import com.library.domain.enums.FineStatus;
import com.library.domain.enums.LoanStatus;
import com.library.domain.enums.MembershipType;
import com.library.domain.enums.ReservationStatus;
import com.library.domain.enums.Role;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Docker gerektirmeyen, V1__init.sql dosyasının Java kodu ile tutarlılığını doğrulayan hızlı test.
 * (Gerçek veritabanı davranışı {@code MigrationIT} içinde sınanır.)
 */
class SchemaScriptTest {

    private static String sql;

    @BeforeAll
    static void loadScript() throws IOException {
        try (InputStream in = SchemaScriptTest.class.getResourceAsStream("/db/migration/V1__init.sql")) {
            assertThat(in).as("V1__init.sql classpath içinde bulunmalı").isNotNull();
            sql = new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    private static List<String> enumValuesInSql(String typeName) {
        Matcher m = Pattern.compile("CREATE TYPE " + typeName + "\\s+AS ENUM \\(([^)]*)\\)").matcher(sql);
        assertThat(m.find()).as(typeName + " tipi script içinde tanımlı olmalı").isTrue();
        return Arrays.stream(m.group(1).split(","))
                .map(v -> v.strip().replace("'", ""))
                .toList();
    }

    private static List<String> names(Enum<?>[] values) {
        return Arrays.stream(values).map(Enum::name).toList();
    }

    @Test
    void sqlEnumTypes_matchJavaEnums() {
        assertThat(enumValuesInSql("role_enum")).containsExactlyInAnyOrderElementsOf(names(Role.values()));
        assertThat(enumValuesInSql("membership_enum"))
                .containsExactlyInAnyOrderElementsOf(names(MembershipType.values()));
        assertThat(enumValuesInSql("copy_status_enum"))
                .containsExactlyInAnyOrderElementsOf(names(CopyStatus.values()));
        assertThat(enumValuesInSql("loan_status_enum"))
                .containsExactlyInAnyOrderElementsOf(names(LoanStatus.values()));
        assertThat(enumValuesInSql("reservation_status_enum"))
                .containsExactlyInAnyOrderElementsOf(names(ReservationStatus.values()));
        assertThat(enumValuesInSql("fine_status_enum"))
                .containsExactlyInAnyOrderElementsOf(names(FineStatus.values()));
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "users", "members", "publishers", "authors", "categories",
            "books", "book_copies", "loans", "reservations", "fines"})
    void baseEntityTables_haveAuditColumnsAndTrigger(String table) {
        Matcher m = Pattern.compile("CREATE TABLE " + table + " \\((.*?)\\n\\);", Pattern.DOTALL).matcher(sql);
        assertThat(m.find()).as(table + " tablosu tanımlı olmalı").isTrue();
        String body = m.group(1);

        assertThat(body).contains("created_at").contains("updated_at");
        assertThat(sql).contains("CREATE TRIGGER trg_" + table + "_updated_at");
    }

    @ParameterizedTest
    @ValueSource(strings = {"payments", "notifications", "audit_logs"})
    void appendOnlyTables_haveNoUpdatedAt(String table) {
        Matcher m = Pattern.compile("CREATE TABLE " + table + " \\((.*?)\\n\\);", Pattern.DOTALL).matcher(sql);
        assertThat(m.find()).isTrue();

        assertThat(m.group(1)).doesNotContain("updated_at");
    }
}
