package com.library.config;

import com.library.domain.enums.Role;
import com.library.domain.exception.AuthenticationException;
import com.library.dto.BookDetails;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Map;
import java.util.Properties;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Composition root'un uçtan uca testi: gerçek PostgreSQL ile uygulamanın ayağa kalkması,
 * ilk yöneticinin oluşması ve servislerin birbirine doğru bağlanması.
 */
@Testcontainers(disabledWithoutDocker = true)
class AppContextIT {

    @Container
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16-alpine")
            .withDatabaseName("test")
            .withUsername("test")
            .withPassword("test");

    private static ConnectionPool adminPool;

    @BeforeAll
    static void setUpClass() {
        adminPool = new ConnectionPool(new DatabaseConfig(
                POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword(),
                "AppContextAdminPool", 2, 1, 5_000, 0, 0, 0));
        new DatabaseMigrator(adminPool.getDataSource(),
                new AppProperties(new Properties(), Map.of(), new Properties(), Map.of())).migrate();
    }

    @AfterAll
    static void tearDownClass() {
        if (adminPool != null) {
            adminPool.close();
        }
    }

    @BeforeEach
    void cleanDatabase() throws SQLException {
        try (Connection conn = adminPool.getConnection();
             Statement stmt = conn.createStatement()) {
            stmt.execute("TRUNCATE TABLE loans, book_copies, books, book_authors, book_categories, "
                    + "authors, categories, publishers, members, users RESTART IDENTITY CASCADE");
        }
    }

    private static AppProperties properties(String adminPassword) {
        Properties system = new Properties();
        system.setProperty("db.url", POSTGRES.getJdbcUrl());
        system.setProperty("db.username", POSTGRES.getUsername());
        system.setProperty("db.password", POSTGRES.getPassword());
        system.setProperty("db.pool.maximum-size", "3");
        system.setProperty("db.pool.minimum-idle", "1");
        system.setProperty("security.bcrypt-cost", "4");
        if (adminPassword != null) {
            system.setProperty("admin.password", adminPassword);
        }
        return new AppProperties(new Properties(), Map.of(), system, Map.of());
    }

    @Test
    void create_onEmptySystem_createsAdminAndWiresServices() {
        try (AppContext context = AppContext.create(properties("Baslangic2026"))) {
            assertThrows(AuthenticationException.class, () -> context.bookService().listAll());

            context.authService().login("admin", "Baslangic2026");
            assertEquals(Role.ADMIN, context.sessionContext().requireCurrent().role());

            Long bookId = context.bookService().createBook(
                    new BookDetails(null, "Bağlama Testi", null, null, null, null, null, null, null)).getId();
            assertEquals(1, context.bookService().searchByTitle("bağlama").size());
            assertNotNull(context.bookCopyService().addCopy(bookId, "BC-8001", null).getId());
            assertEquals(1, context.bookCopyService().countAvailable(bookId));
            assertEquals(1, context.userService().listAll().size());
        }
    }

    @Test
    void create_onEmptySystemWithoutAdminPassword_failsWithClearMessage() {
        IllegalStateException failure = assertThrows(IllegalStateException.class,
                () -> AppContext.create(properties(null)));

        assertTrue(failure.getMessage().contains("LIBRARY_ADMIN_PASSWORD"));
    }

    @Test
    void create_whenUsersExist_ignoresAdminPasswordAndStartsWithoutIt() {
        try (AppContext first = AppContext.create(properties("Baslangic2026"))) {
            first.authService().login("admin", "Baslangic2026");
        }

        try (AppContext second = AppContext.create(properties(null))) {
            second.authService().login("admin", "Baslangic2026");
            assertEquals(1, second.userService().listAll().size());
        }
    }
}
