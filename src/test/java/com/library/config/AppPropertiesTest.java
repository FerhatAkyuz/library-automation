package com.library.config;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Properties;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class AppPropertiesTest {

    private static Properties props(String... keyValues) {
        Properties properties = new Properties();
        for (int i = 0; i < keyValues.length; i += 2) {
            properties.setProperty(keyValues[i], keyValues[i + 1]);
        }
        return properties;
    }

    @Test
    void environmentVariable_beatsEveryOtherSource() {
        AppProperties p = new AppProperties(
                props("db.url", "file"), Map.of("LIBRARY_DB_URL", "env"),
                props("db.url", "sys"), Map.of("LIBRARY_DB_URL", "dotenv"));

        assertThat(p.getRequired("db.url")).isEqualTo("env");
    }

    @Test
    void systemProperty_beatsDotEnvAndFile() {
        AppProperties p = new AppProperties(
                props("db.url", "file"), Map.of(),
                props("db.url", "sys"), Map.of("LIBRARY_DB_URL", "dotenv"));

        assertThat(p.getRequired("db.url")).isEqualTo("sys");
    }

    @Test
    void dotEnv_beatsFile() {
        AppProperties p = new AppProperties(
                props("db.url", "file"), Map.of(),
                props(), Map.of("LIBRARY_DB_URL", "dotenv"));

        assertThat(p.getRequired("db.url")).isEqualTo("dotenv");
    }

    @Test
    void file_isUsedAsLastResort() {
        AppProperties p = new AppProperties(props("db.url", "file"), Map.of(), props(), Map.of());

        assertThat(p.getRequired("db.url")).isEqualTo("file");
    }

    @Test
    void blankValues_areTreatedAsUndefined() {
        AppProperties p = new AppProperties(
                props("db.url", "file"), Map.of("LIBRARY_DB_URL", "   "), props(), Map.of());

        assertThat(p.getRequired("db.url")).isEqualTo("file");
    }

    @Test
    void toEnvKey_convertsDotsAndDashes() {
        assertThat(AppProperties.toEnvKey("db.pool.maximum-size"))
                .isEqualTo("LIBRARY_DB_POOL_MAXIMUM_SIZE");
    }

    @Test
    void getRequired_whenMissing_mentionsEnvironmentVariableName() {
        AppProperties p = new AppProperties(props(), Map.of(), props(), Map.of());

        assertThatThrownBy(() -> p.getRequired("db.password"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("LIBRARY_DB_PASSWORD");
    }

    @Test
    void getInt_usesDefaultParsesValueAndRejectsGarbage() {
        AppProperties p = new AppProperties(
                props("a", "42", "b", "abc"), Map.of(), props(), Map.of());

        assertThat(p.getInt("missing", 7)).isEqualTo(7);
        assertThat(p.getInt("a", 7)).isEqualTo(42);
        assertThatThrownBy(() -> p.getInt("b", 7))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("sayı olmalıdır");
    }

    @Test
    void getBoolean_isStrict() {
        AppProperties p = new AppProperties(
                props("yes", "TRUE", "bad", "evet"), Map.of(), props(), Map.of());

        assertThat(p.getBoolean("yes", false)).isTrue();
        assertThat(p.getBoolean("missing", true)).isTrue();
        assertThatThrownBy(() -> p.getBoolean("bad", false))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void parseDotEnv_handlesCommentsQuotesBomAndForeignKeys() {
        Map<String, String> parsed = AppProperties.parseDotEnv(List.of(
                "\uFEFF# yorum satırı",
                "",
                "LIBRARY_DB_URL=jdbc:postgresql://localhost:5432/library_db",
                "LIBRARY_DB_PASSWORD=\"s3cret#1\"",
                "POSTGRES_PASSWORD=ignored",
                "gecersiz satir"));

        assertThat(parsed)
                .containsEntry("LIBRARY_DB_URL", "jdbc:postgresql://localhost:5432/library_db")
                .containsEntry("LIBRARY_DB_PASSWORD", "s3cret#1")
                .doesNotContainKey("POSTGRES_PASSWORD")
                .hasSize(2);
    }

    @Test
    void parseDotEnv_removesBomFromFirstLineKey() {
        Map<String, String> parsed = AppProperties.parseDotEnv(
                List.of("\uFEFFLIBRARY_DB_USERNAME=library_user"));

        assertThat(parsed).containsEntry("LIBRARY_DB_USERNAME", "library_user");
    }
}
