package com.library.service.impl;

import com.library.config.AppProperties;
import com.library.config.ConnectionPool;
import com.library.config.DatabaseConfig;
import com.library.config.DatabaseMigrator;
import com.library.domain.enums.Role;
import com.library.domain.exception.AuthenticationException;
import com.library.domain.exception.AuthorizationException;
import com.library.domain.exception.BusinessRuleException;
import com.library.domain.model.User;
import com.library.repository.jdbc.JdbcTransactionManager;
import com.library.repository.jdbc.JdbcUserRepository;
import com.library.security.Authorizer;
import com.library.security.BCryptPasswordHasher;
import com.library.security.PasswordHasher;
import com.library.security.SessionContext;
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
 * Kimlik doğrulama ve yetkilendirme akışının gerçek PostgreSQL ve gerçek BCrypt ile uçtan uca testi.
 */
@Testcontainers(disabledWithoutDocker = true)
class AuthFlowIT {

    private static final String ADMIN_PASSWORD = "Baslangic2026";

    @Container
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16-alpine")
            .withDatabaseName("test")
            .withUsername("test")
            .withPassword("test");

    private static ConnectionPool pool;
    private static JdbcUserRepository userRepository;
    private static final PasswordHasher HASHER = new BCryptPasswordHasher(4);

    private SessionContext session;
    private AuthServiceImpl authService;
    private UserServiceImpl userService;

    @BeforeAll
    static void setUpClass() {
        DatabaseConfig config = new DatabaseConfig(
                POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword(),
                "AuthFlowTestPool", 3, 1, 5_000, 0, 0, 0);
        pool = new ConnectionPool(config);
        new DatabaseMigrator(pool.getDataSource(),
                new AppProperties(new Properties(), Map.of(), new Properties(), Map.of())).migrate();
        userRepository = new JdbcUserRepository(pool);
    }

    @AfterAll
    static void tearDownClass() {
        if (pool != null) {
            pool.close();
        }
    }

    @BeforeEach
    void setUp() throws SQLException {
        try (Connection conn = pool.getConnection();
             Statement stmt = conn.createStatement()) {
            stmt.execute("TRUNCATE TABLE loans, book_copies, books, book_authors, book_categories, "
                    + "authors, categories, publishers, members, users RESTART IDENTITY CASCADE");
        }
        session = new SessionContext();
        authService = new AuthServiceImpl(userRepository, HASHER, session);
        userService = new UserServiceImpl(userRepository, HASHER, new Authorizer(session), session,
                new JdbcTransactionManager(pool));
        assertTrue(new InitialAdminInitializer(userRepository, HASHER).ensureInitialAdmin(ADMIN_PASSWORD));
    }

    @Test
    void initialAdmin_isCreatedOnceAndOnlyHashIsStored() {
        User admin = userRepository.findByUsername("admin").orElseThrow();

        assertEquals(Role.ADMIN, admin.getRole());
        assertNotEquals(ADMIN_PASSWORD, admin.getPasswordHash());
        assertTrue(admin.getPasswordHash().startsWith("$2a$"));
        assertFalse(new InitialAdminInitializer(userRepository, HASHER).ensureInitialAdmin("Baska12345"));
        assertEquals(1, userRepository.count());
    }

    @Test
    void adminCreatesLibrarian_whoCanLoginButCannotManageUsers() {
        authService.login("ADMIN", ADMIN_PASSWORD);
        userService.createUser("kutuphaneci", "Kitap12345", "Kütüphane Görevlisi", Role.LIBRARIAN);
        authService.logout();

        authService.login("kutuphaneci", "Kitap12345");

        assertEquals(Role.LIBRARIAN, session.requireCurrent().role());
        assertThrows(AuthorizationException.class,
                () -> userService.createUser("baska", "Sifre12345", "Baska", Role.MEMBER));
        assertThrows(AuthorizationException.class, () -> userService.listAll());
    }

    @Test
    void wrongPasswordAndUnknownUser_failWithSameMessage() {
        AuthenticationException wrongPassword = assertThrows(AuthenticationException.class,
                () -> authService.login("admin", "Yanlis12345"));
        AuthenticationException unknownUser = assertThrows(AuthenticationException.class,
                () -> authService.login("yok", "Yanlis12345"));

        assertEquals(wrongPassword.getMessage(), unknownUser.getMessage());
        assertTrue(session.current().isEmpty());
    }

    @Test
    void deactivatedUser_cannotLoginUntilReactivated() {
        authService.login("admin", ADMIN_PASSWORD);
        User created = userService.createUser("gecici", "Gecici12345", "Geçici Kişi", Role.LIBRARIAN);
        userService.setActive(created.getId(), false);
        authService.logout();

        assertThrows(AuthenticationException.class, () -> authService.login("gecici", "Gecici12345"));

        authService.login("admin", ADMIN_PASSWORD);
        userService.setActive(created.getId(), true);
        authService.logout();

        authService.login("gecici", "Gecici12345");
        assertEquals("gecici", session.requireCurrent().username());
    }

    @Test
    void changeOwnPassword_oldPasswordStopsWorking() {
        authService.login("admin", ADMIN_PASSWORD);

        userService.changeOwnPassword(ADMIN_PASSWORD, "Yeni2026Sifre");
        authService.logout();

        assertThrows(AuthenticationException.class, () -> authService.login("admin", ADMIN_PASSWORD));
        authService.login("admin", "Yeni2026Sifre");
        assertTrue(session.current().isPresent());
    }

    @Test
    void lastActiveAdmin_cannotBeDemotedOrDeactivated() {
        authService.login("admin", ADMIN_PASSWORD);
        Long adminId = session.requireCurrent().id();

        assertThrows(BusinessRuleException.class, () -> userService.changeRole(adminId, Role.LIBRARIAN));
        assertThrows(BusinessRuleException.class, () -> userService.setActive(adminId, false));
        assertEquals(Role.ADMIN, userRepository.findById(adminId).orElseThrow().getRole());
    }

    @Test
    void duplicateUsername_isRejectedCaseInsensitively() {
        authService.login("admin", ADMIN_PASSWORD);

        assertThrows(BusinessRuleException.class,
                () -> userService.createUser("ADMIN", "Sifre12345", "Kopya", Role.LIBRARIAN));
    }
}
