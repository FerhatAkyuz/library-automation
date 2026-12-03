package com.library.config;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.Instant;
import java.util.HashSet;
import java.util.Map;
import java.util.Properties;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Gerçek PostgreSQL üzerinde migration davranışını sınar (Docker gerekir; yoksa atlanır).
 */
@Testcontainers(disabledWithoutDocker = true)
class MigrationIT {

    @Container
    private static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16-alpine");

    private static ConnectionPool pool;
    private static int firstRunApplied;
    private static int secondRunApplied;

    @BeforeAll
    static void migrate() {
        pool = new ConnectionPool(new DatabaseConfig(
                POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword(),
                "MigrationTestPool", 3, 1, 5_000, 0, 0, 0));
        AppProperties properties = new AppProperties(new Properties(), Map.of(), new Properties(), Map.of());
        DatabaseMigrator migrator = new DatabaseMigrator(pool.getDataSource(), properties);
        firstRunApplied = migrator.migrate();
        secondRunApplied = migrator.migrate();
    }

    @AfterAll
    static void shutdown() {
        pool.close();
    }

    private static void run(String sql) throws SQLException {
        try (Connection c = pool.getConnection(); Statement s = c.createStatement()) {
            s.execute(sql);
        }
    }

    @Test
    void migration_appliesOnceAndIsIdempotent() {
        assertThat(firstRunApplied).isGreaterThanOrEqualTo(1);
        assertThat(secondRunApplied).isZero();
    }

    @Test
    void allExpectedTables_exist() throws SQLException {
        Set<String> tables = new HashSet<>();
        try (Connection c = pool.getConnection(); Statement s = c.createStatement();
             ResultSet rs = s.executeQuery("SELECT table_name FROM information_schema.tables "
                     + "WHERE table_schema = 'public' AND table_type = 'BASE TABLE'")) {
            while (rs.next()) {
                tables.add(rs.getString(1));
            }
        }
        assertThat(tables).contains("users", "members", "publishers", "authors", "categories", "books",
                "book_authors", "book_categories", "book_copies", "loans", "reservations", "fines",
                "payments", "notifications", "audit_logs");
    }

    @Test
    void updatedAtTrigger_bumpsUpdatedAtButNotCreatedAt() throws Exception {
        run("INSERT INTO publishers (name) VALUES ('Trigger Test Yayinevi')");
        Instant[] before = readTimestamps();
        Thread.sleep(50);

        run("UPDATE publishers SET name = 'Trigger Test Yayinevi 2' WHERE name = 'Trigger Test Yayinevi'");
        Instant[] after = readTimestamps();

        assertThat(after[0]).isEqualTo(before[0]);
        assertThat(after[1]).isAfter(before[1]);
    }

    private static Instant[] readTimestamps() throws SQLException {
        try (Connection c = pool.getConnection(); Statement s = c.createStatement();
             ResultSet rs = s.executeQuery("SELECT created_at, updated_at FROM publishers "
                     + "WHERE name LIKE 'Trigger Test Yayinevi%'")) {
            rs.next();
            return new Instant[] {rs.getTimestamp(1).toInstant(), rs.getTimestamp(2).toInstant()};
        }
    }

    @Test
    void sameCopy_cannotBeLoanedTwiceAtTheSameTime() throws SQLException {
        run("INSERT INTO users (username, password_hash, full_name, role) "
                + "VALUES ('it_admin', 'x', 'IT Admin', 'ADMIN')");
        run("INSERT INTO members (member_no, full_name) VALUES ('M-IT-1', 'IT Uye')");
        run("INSERT INTO books (title) VALUES ('IT Kitap')");
        run("INSERT INTO book_copies (book_id, barcode) SELECT id, 'BC-IT-1' FROM books WHERE title = 'IT Kitap'");

        String loan = "INSERT INTO loans (member_id, copy_id, processed_by, due_date) "
                + "SELECT m.id, c.id, u.id, CURRENT_DATE + 14 FROM members m, book_copies c, users u "
                + "WHERE m.member_no = 'M-IT-1' AND c.barcode = 'BC-IT-1' AND u.username = 'it_admin'";
        run(loan);

        assertThatThrownBy(() -> run(loan))
                .isInstanceOf(SQLException.class)
                .hasMessageContaining("uq_active_loan_per_copy");
    }
}
