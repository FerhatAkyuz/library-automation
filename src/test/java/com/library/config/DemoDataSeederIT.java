package com.library.config;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Map;
import java.util.Properties;

import static org.assertj.core.api.Assertions.assertThat;

@Testcontainers(disabledWithoutDocker = true)
class DemoDataSeederIT {

    @Container
    static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:16-alpine")
            .withDatabaseName("test")
            .withUsername("test")
            .withPassword("test");

    private static ConnectionPool pool;

    @BeforeAll
    static void setUpClass() throws SQLException {
        pool = new ConnectionPool(new DatabaseConfig(
                POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword(),
                "SeedTestPool", 3, 1, 5_000, 0, 0, 0));
        new DatabaseMigrator(pool.getDataSource(),
                new AppProperties(new Properties(), Map.of(), new Properties(), Map.of())).migrate();
    }

    @BeforeEach
    void resetData() throws SQLException {
        try (Connection conn = pool.getConnection(); Statement stmt = conn.createStatement()) {
            stmt.execute("TRUNCATE TABLE loans, book_copies, books, book_authors, book_categories, "
                    + "authors, categories, publishers, members, users RESTART IDENTITY CASCADE");
            stmt.execute("INSERT INTO users (username, password_hash, full_name, role) "
                    + "VALUES ('admin', 'x', 'Yönetici', 'ADMIN'::role_enum)");
        }
    }

    @AfterAll
    static void tearDownClass() {
        if (pool != null) {
            pool.close();
        }
    }

    @Test
    void seed_loadsCatalogMembersAndLoans_onlyOnce() throws SQLException {
        assertThat(DemoDataSeeder.seed(pool.getDataSource())).isTrue();

        assertThat(count("SELECT count(*) FROM books")).isGreaterThan(1000);
        assertThat(count("SELECT count(*) FROM categories")).isGreaterThanOrEqualTo(17);
        assertThat(count("SELECT count(*) FROM book_copies")).isGreaterThan(3000);
        assertThat(count("SELECT count(*) FROM members")).isGreaterThanOrEqualTo(50);
        assertThat(count("SELECT count(*) FROM books b WHERE NOT EXISTS "
                + "(SELECT 1 FROM book_authors ba WHERE ba.book_id = b.id)")).isZero();
        assertThat(count("SELECT count(*) FROM book_copies WHERE status = 'LOANED'"))
                .isEqualTo(count("SELECT count(*) FROM loans WHERE return_date IS NULL"));

        assertThat(count("SELECT count(*) FROM audit_logs"))
                .as("toplu örnek veri denetim günlüğüne yazılmamalı").isZero();

        long books = count("SELECT count(*) FROM books");
        assertThat(DemoDataSeeder.seed(pool.getDataSource())).isFalse();
        assertThat(count("SELECT count(*) FROM books")).isEqualTo(books);
    }

    @Test
    void seedModernClassics_addsSeriesOnce() throws SQLException {
        DemoDataSeeder.seed(pool.getDataSource());

        assertThat(DemoDataSeeder.seedModernClassics(pool.getDataSource())).isTrue();

        assertThat(count("SELECT count(*) FROM book_categories bc JOIN categories c ON c.id = bc.category_id "
                + "WHERE c.name = 'Modern Klasikler'")).isGreaterThan(150);
        long books = count("SELECT count(*) FROM books");
        assertThat(DemoDataSeeder.seedModernClassics(pool.getDataSource())).isFalse();
        assertThat(count("SELECT count(*) FROM books")).isEqualTo(books);
    }

    private static long count(String sql) throws SQLException {
        try (Connection conn = pool.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            rs.next();
            return rs.getLong(1);
        }
    }
}
