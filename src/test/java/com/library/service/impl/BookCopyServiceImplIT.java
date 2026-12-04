package com.library.service.impl;

import com.library.config.AppProperties;
import com.library.config.ConnectionPool;
import com.library.config.DatabaseConfig;
import com.library.config.DatabaseMigrator;
import com.library.domain.enums.CopyStatus;
import com.library.domain.enums.MembershipType;
import com.library.domain.enums.Role;
import com.library.domain.exception.BusinessRuleException;
import com.library.domain.exception.NotFoundException;
import com.library.domain.model.Book;
import com.library.domain.model.BookCopy;
import com.library.domain.model.Loan;
import com.library.domain.model.Member;
import com.library.domain.model.User;
import com.library.repository.jdbc.JdbcBookCopyRepository;
import com.library.repository.jdbc.JdbcBookRepository;
import com.library.repository.jdbc.JdbcLoanRepository;
import com.library.repository.jdbc.JdbcMemberRepository;
import com.library.repository.jdbc.JdbcTransactionManager;
import com.library.repository.jdbc.JdbcUserRepository;
import com.library.security.AuthenticatedUser;
import com.library.security.Authorizer;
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
import java.time.LocalDate;
import java.util.Map;
import java.util.Properties;

import static org.junit.jupiter.api.Assertions.*;

@Testcontainers(disabledWithoutDocker = true)
class BookCopyServiceImplIT {

    @Container
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16-alpine")
            .withDatabaseName("test")
            .withUsername("test")
            .withPassword("test");

    private static ConnectionPool pool;
    private static JdbcBookRepository books;
    private static JdbcBookCopyRepository copies;
    private static JdbcLoanRepository loans;
    private static JdbcMemberRepository members;
    private static JdbcUserRepository users;
    private static final SessionContext SESSION = new SessionContext();
    private static BookCopyServiceImpl service;

    @BeforeAll
    static void setUpClass() {
        DatabaseConfig config = new DatabaseConfig(
                POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword(),
                "BookCopyServiceTestPool", 3, 1, 5_000, 0, 0, 0);
        pool = new ConnectionPool(config);
        new DatabaseMigrator(pool.getDataSource(),
                new AppProperties(new Properties(), Map.of(), new Properties(), Map.of())).migrate();
        JdbcTransactionManager tx = new JdbcTransactionManager(pool);
        books = new JdbcBookRepository(pool, tx);
        copies = new JdbcBookCopyRepository(pool);
        loans = new JdbcLoanRepository(pool);
        members = new JdbcMemberRepository(pool);
        users = new JdbcUserRepository(pool);
        service = new BookCopyServiceImpl(copies, books, loans, tx, new Authorizer(SESSION));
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
        loginAs(Role.ADMIN);
    }

    private static void loginAs(Role role) {
        SESSION.start(new AuthenticatedUser(1L, "kullanici", "Kullanıcı", role));
    }

    private Long newBook() {
        return books.save(new Book("Temiz Kod")).getId();
    }

    @Test
    void addCopy_persistsAvailableCopyAndCountsIt() {
        Long bookId = newBook();

        BookCopy created = service.addCopy(bookId, "BC-7001", "A-01");
        service.addCopy(bookId, "BC-7002", null);

        assertEquals(CopyStatus.AVAILABLE, service.getById(created.getId()).getStatus());
        assertEquals(2, service.listByBookId(bookId).size());
        assertEquals(2, service.countAvailable(bookId));
        assertTrue(service.findByBarcode("BC-7001").isPresent());
    }

    @Test
    void addCopy_duplicateBarcodeAndUnknownBook_areRejected() {
        Long bookId = newBook();
        service.addCopy(bookId, "BC-7003", null);

        assertThrows(BusinessRuleException.class, () -> service.addCopy(bookId, "BC-7003", null));
        assertThrows(NotFoundException.class, () -> service.addCopy(99999L, "BC-7004", null));
        assertEquals(1, service.listByBookId(bookId).size());
    }

    @Test
    void lostThenRecovered_updatesAvailableCount() {
        Long bookId = newBook();
        BookCopy copy = service.addCopy(bookId, "BC-7005", null);

        service.markLost(copy.getId());
        assertEquals(0, service.countAvailable(bookId));

        service.markRecovered(copy.getId());
        assertEquals(1, service.countAvailable(bookId));
    }

    @Test
    void removeCopy_withLoanHistoryIsRejected_withoutHistorySucceeds() {
        Long bookId = newBook();
        BookCopy used = service.addCopy(bookId, "BC-7006", null);
        BookCopy unused = service.addCopy(bookId, "BC-7007", null);
        User staff = users.save(new User("gorevli", "hash12345", "Görevli", Role.LIBRARIAN));
        Member member = members.save(new Member("M-7001", "Üye", null, MembershipType.STANDARD));
        loans.save(new Loan(member.getId(), used.getId(), staff.getId(),
                LocalDate.of(2026, 11, 1), LocalDate.of(2026, 11, 15)));

        assertThrows(BusinessRuleException.class, () -> service.removeCopy(used.getId()));
        service.removeCopy(unused.getId());

        assertEquals(1, service.listByBookId(bookId).size());
    }
}
