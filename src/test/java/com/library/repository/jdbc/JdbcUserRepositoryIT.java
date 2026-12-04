package com.library.repository.jdbc;

import com.library.config.AppProperties;
import com.library.config.ConnectionPool;
import com.library.config.DatabaseConfig;
import com.library.config.DatabaseMigrator;
import com.library.domain.enums.Role;
import com.library.domain.exception.BusinessRuleException;
import com.library.domain.model.User;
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
import java.util.Optional;
import java.util.Properties;

import static org.junit.jupiter.api.Assertions.*;

@Testcontainers(disabledWithoutDocker = true)
class JdbcUserRepositoryIT {

    private static final String HASH = "$2a$12$abcdefghijklmnopqrstuvabcdefghijklmnopqrstuvabcdefghi";

    @Container
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16-alpine")
            .withDatabaseName("test")
            .withUsername("test")
            .withPassword("test");

    private static ConnectionPool pool;
    private static JdbcUserRepository repository;

    @BeforeAll
    static void setUpClass() {
        DatabaseConfig config = new DatabaseConfig(
                POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword(),
                "UserRepoTestPool", 3, 1, 5_000, 0, 0, 0);
        pool = new ConnectionPool(config);
        new DatabaseMigrator(pool.getDataSource(),
                new AppProperties(new Properties(), Map.of(), new Properties(), Map.of())).migrate();
        repository = new JdbcUserRepository(pool);
    }

    @AfterAll
    static void tearDownClass() {
        if (pool != null) {
            pool.close();
        }
    }

    @BeforeEach
    void cleanDatabase() throws SQLException {
        try (Connection conn = pool.getConnection();
             Statement stmt = conn.createStatement()) {
            stmt.execute("TRUNCATE TABLE loans, book_copies, books, book_authors, book_categories, "
                    + "authors, categories, publishers, members, users RESTART IDENTITY CASCADE");
        }
    }

    @Test
    void saveAndFindById_persistsAllFieldsAndRoleEnum() {
        User saved = repository.save(new User("Ayse.Demir", HASH, "Ayşe Demir", Role.LIBRARIAN));

        assertNotNull(saved.getId());
        assertNotNull(saved.getCreatedAt());
        User loaded = repository.findById(saved.getId()).orElseThrow();
        assertEquals("ayse.demir", loaded.getUsername());
        assertEquals(HASH, loaded.getPasswordHash());
        assertEquals("Ayşe Demir", loaded.getFullName());
        assertEquals(Role.LIBRARIAN, loaded.getRole());
        assertTrue(loaded.isActive());
    }

    @Test
    void findByUsername_isCaseInsensitive() {
        repository.save(new User("mehmet", HASH, "Mehmet Can", Role.ADMIN));

        Optional<User> found = repository.findByUsername("  MEHMET ");

        assertTrue(found.isPresent());
        assertEquals(Role.ADMIN, found.get().getRole());
        assertTrue(repository.findByUsername("yok").isEmpty());
    }

    @Test
    void existsByUsername_reflectsStoredUsers() {
        repository.save(new User("zeynep", HASH, "Zeynep K", Role.MEMBER));

        assertTrue(repository.existsByUsername("ZEYNEP"));
        assertFalse(repository.existsByUsername("baska"));
    }

    @Test
    void save_duplicateUsername_throwsBusinessRuleException() {
        repository.save(new User("tekrar", HASH, "Bir", Role.MEMBER));

        assertThrows(BusinessRuleException.class,
                () -> repository.save(new User("tekrar", HASH, "Iki", Role.MEMBER)));
    }

    @Test
    void update_changesRoleActiveAndHash() {
        User user = repository.save(new User("guncel", HASH, "Güncel Kişi", Role.MEMBER));
        user.setRole(Role.LIBRARIAN);
        user.setActive(false);
        user.setPasswordHash("yeni-hash");
        repository.save(user);

        User loaded = repository.findById(user.getId()).orElseThrow();
        assertEquals(Role.LIBRARIAN, loaded.getRole());
        assertFalse(loaded.isActive());
        assertEquals("yeni-hash", loaded.getPasswordHash());
    }

    @Test
    void countActiveByRole_countsOnlyActiveUsersOfThatRole() {
        repository.save(new User("admin1", HASH, "Admin Bir", Role.ADMIN));
        User passive = repository.save(new User("admin2", HASH, "Admin Iki", Role.ADMIN));
        passive.setActive(false);
        repository.save(passive);
        repository.save(new User("kutuphane", HASH, "Kütüphaneci", Role.LIBRARIAN));

        assertEquals(1, repository.countActiveByRole(Role.ADMIN));
        assertEquals(1, repository.countActiveByRole(Role.LIBRARIAN));
        assertEquals(0, repository.countActiveByRole(Role.MEMBER));
    }
}
