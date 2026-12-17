package com.library.config;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Properties;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * V2 denetim tetikleyicilerinin gerçek PostgreSQL üzerindeki davranışı: ödünç, kitap ve üye
 * değişiklikleri {@code audit_logs} tablosuna düşer; {@code library.audit = 'off'} ile susturulabilir.
 */
@Testcontainers(disabledWithoutDocker = true)
class AuditTrailIT {

    @Container
    private static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:16-alpine");

    private static ConnectionPool pool;

    @BeforeAll
    static void migrate() {
        pool = new ConnectionPool(new DatabaseConfig(
                POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword(),
                "AuditTestPool", 3, 1, 5_000, 0, 0, 0));
        AppProperties properties = new AppProperties(new Properties(), Map.of(), new Properties(), Map.of());
        new DatabaseMigrator(pool.getDataSource(), properties).migrate();
    }

    @AfterAll
    static void shutdown() {
        pool.close();
    }

    @BeforeEach
    void clean() throws SQLException {
        run("TRUNCATE loans, book_copies, books, book_authors, book_categories, authors, categories, "
                + "publishers, members, users RESTART IDENTITY CASCADE");
        run("INSERT INTO users (username, password_hash, full_name, role) VALUES ('audit_admin', 'x', 'Denetim', 'ADMIN')");
    }

    private static void run(String sql) throws SQLException {
        try (Connection c = pool.getConnection(); Statement s = c.createStatement()) {
            s.execute(sql);
        }
    }

    private static List<String> actions() throws SQLException {
        List<String> result = new ArrayList<>();
        try (Connection c = pool.getConnection(); Statement s = c.createStatement();
             ResultSet rs = s.executeQuery("SELECT action FROM audit_logs ORDER BY id")) {
            while (rs.next()) {
                result.add(rs.getString(1));
            }
        }
        return result;
    }

    @Test
    void loanLifecycle_isRecordedWithTheStaffMember() throws SQLException {
        run("INSERT INTO members (member_no, full_name) VALUES ('M-A-1', 'Denetim Uye')");
        run("INSERT INTO books (title) VALUES ('Denetim Kitap')");
        run("INSERT INTO book_copies (book_id, barcode) SELECT id, 'BC-A-1' FROM books");
        run("INSERT INTO loans (member_id, copy_id, processed_by, due_date) "
                + "SELECT m.id, c.id, u.id, CURRENT_DATE + 14 FROM members m, book_copies c, users u");
        run("UPDATE loans SET due_date = due_date + 7, renew_count = 1");
        run("UPDATE loans SET return_date = CURRENT_DATE, status = 'RETURNED'");

        assertThat(actions()).containsExactly("MEMBER_CREATED", "BOOK_CREATED",
                "LOAN_CREATED", "LOAN_RENEWED", "LOAN_RETURNED");
        try (Connection c = pool.getConnection(); Statement s = c.createStatement();
             ResultSet rs = s.executeQuery("SELECT count(*) FROM audit_logs a JOIN users u ON u.id = a.user_id "
                     + "WHERE a.action LIKE 'LOAN_%' AND u.username = 'audit_admin'")) {
            rs.next();
            assertThat(rs.getLong(1)).isEqualTo(3);
        }
    }

    @Test
    void bookAndMemberChanges_areRecordedButNoiseIsIgnored() throws SQLException {
        run("INSERT INTO books (title) VALUES ('Eski Baslik')");
        run("UPDATE books SET title = 'Yeni Baslik'");
        run("UPDATE books SET page_count = 120");
        run("DELETE FROM books");
        run("INSERT INTO members (member_no, full_name) VALUES ('M-A-2', 'Pasif Uye')");
        run("UPDATE members SET active = FALSE");
        run("UPDATE members SET phone = '555'");

        assertThat(actions()).containsExactly("BOOK_CREATED", "BOOK_UPDATED", "BOOK_DELETED",
                "MEMBER_CREATED", "MEMBER_DEACTIVATED", "MEMBER_UPDATED");
    }

    @Test
    void auditCanBeSilencedPerTransaction() throws SQLException {
        try (Connection c = pool.getConnection()) {
            c.setAutoCommit(false);
            try (Statement s = c.createStatement()) {
                s.execute("SET LOCAL library.audit = 'off'");
                s.execute("INSERT INTO members (member_no, full_name) VALUES ('M-A-3', 'Sessiz Uye')");
                c.commit();
            }
        }

        assertThat(actions()).isEmpty();
        run("INSERT INTO members (member_no, full_name) VALUES ('M-A-4', 'Sesli Uye')");
        assertThat(actions()).containsExactly("MEMBER_CREATED");
    }
}
