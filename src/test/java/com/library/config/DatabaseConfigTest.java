package com.library.config;

import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.Properties;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class DatabaseConfigTest {

    private static final String URL = "jdbc:postgresql://localhost:5432/library_db";

    private static DatabaseConfig valid() {
        return new DatabaseConfig(URL, "library_user", "secret", "TestPool",
                10, 2, 30_000, 600_000, 1_800_000, 0);
    }

    @Test
    void validValues_areAccepted() {
        DatabaseConfig config = valid();

        assertThat(config.url()).isEqualTo(URL);
        assertThat(config.maximumPoolSize()).isEqualTo(10);
    }

    @Test
    void toString_masksPassword() {
        assertThat(valid().toString())
                .doesNotContain("secret")
                .contains("password=****");
    }

    @Test
    void nonPostgresUrl_isRejected() {
        assertThatThrownBy(() -> new DatabaseConfig("jdbc:mysql://x/y", "u", "p", "P", 5, 1, 30_000, 0, 0, 0))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("jdbc:postgresql:");
    }

    @Test
    void blankPassword_isRejected() {
        assertThatThrownBy(() -> new DatabaseConfig(URL, "u", "  ", "P", 5, 1, 30_000, 0, 0, 0))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("db.password");
    }

    @Test
    void minimumIdleGreaterThanMaximum_isRejected() {
        assertThatThrownBy(() -> new DatabaseConfig(URL, "u", "p", "P", 3, 5, 30_000, 0, 0, 0))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("minimum-idle");
    }

    @Test
    void tooSmallTimeouts_areRejected() {
        assertThatThrownBy(() -> new DatabaseConfig(URL, "u", "p", "P", 5, 1, 100, 0, 0, 0))
                .isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> new DatabaseConfig(URL, "u", "p", "P", 5, 1, 30_000, 5_000, 0, 0))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void from_readsValuesAndAppliesDefaults() {
        Properties file = new Properties();
        file.setProperty("db.url", URL);
        file.setProperty("db.username", "library_user");
        AppProperties properties = new AppProperties(
                file, Map.of("LIBRARY_DB_PASSWORD", "from-env"), new Properties(), Map.of());

        DatabaseConfig config = DatabaseConfig.from(properties);

        assertThat(config.password()).isEqualTo("from-env");
        assertThat(config.poolName()).isEqualTo("LibraryPool");
        assertThat(config.maximumPoolSize()).isEqualTo(10);
        assertThat(config.minimumIdle()).isEqualTo(2);
    }

    @Test
    void from_withoutPassword_failsWithHelpfulMessage() {
        Properties file = new Properties();
        file.setProperty("db.url", URL);
        file.setProperty("db.username", "library_user");
        AppProperties properties = new AppProperties(file, Map.of(), new Properties(), Map.of());

        assertThatThrownBy(() -> DatabaseConfig.from(properties))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("LIBRARY_DB_PASSWORD");
    }
}
