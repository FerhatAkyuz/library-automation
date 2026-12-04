package com.library.service.impl;

import com.library.config.AppProperties;
import com.library.config.ConnectionPool;
import com.library.config.DatabaseConfig;
import com.library.config.DatabaseMigrator;
import com.library.domain.enums.MembershipType;
import com.library.domain.enums.Role;
import com.library.domain.model.Book;
import com.library.domain.model.BookCopy;
import com.library.domain.model.Loan;
import com.library.domain.model.Member;
import com.library.domain.model.User;
import com.library.dto.DashboardStats;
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
import java.time.Clock;
import java.time.LocalDate;
import java.util.Map;
import java.util.Properties;

import static org.junit.jupiter.api.Assertions.assertEquals;

@Testcontainers(disabledWithoutDocker = true)
class DashboardServiceImplIT {

    @Container
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16-alpine")
            .withDatabaseName("test")
            .withUsername("test")
            .withPassword("test");

    private static ConnectionPool pool;
    private static JdbcBookRepository books;
    private static JdbcBookCopyRepository copies;
    private static JdbcMemberRepository members;
    private static JdbcLoanRepository loans;
    private static JdbcUserRepository users;
    private static DashboardServiceImpl service;

    @BeforeAll
    static void setUpClass() {
        pool = new ConnectionPool(new DatabaseConfig(
                POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword(),
                "DashboardTestPool", 3, 1, 5_000, 0, 0, 0));
        new DatabaseMigrator(pool.getDataSource(),
                new AppProperties(new Properties(), Map.of(), new Properties(), Map.of())).migrate();
        books = new JdbcBookRepository(pool, new JdbcTransactionManager(pool));
        copies = new JdbcBookCopyRepository(pool);
        members = new JdbcMemberRepository(pool);
        loans = new JdbcLoanRepository(pool);
        users = new JdbcUserRepository(pool);
        SessionContext session = new SessionContext();
        session.start(new AuthenticatedUser(1L, "gorevli", "Görevli", Role.LIBRARIAN));
        service = new DashboardServiceImpl(books, copies, members, loans, new Authorizer(session),
                Clock.systemDefaultZone());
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
    }

    @Test
    void getStats_countsBooksCopiesMembersAndLoans() {
        Long bookId1 = books.save(new Book("Kitap Bir")).getId();
        Long bookId2 = books.save(new Book("Kitap Iki")).getId();
        copies.save(new BookCopy(bookId1, "BC-9001"));
        copies.save(new BookCopy(bookId1, "BC-9002"));
        BookCopy loaned = new BookCopy(bookId2, "BC-9003");
        loaned.markLoaned();
        loaned = copies.save(loaned);

        User staff = users.save(new User("gorevli", "hash12345", "Görevli", Role.LIBRARIAN));
        Member member = members.save(new Member("M-9001", "Üye", null, MembershipType.STANDARD));
        LocalDate today = LocalDate.now();
        loans.save(new Loan(member.getId(), loaned.getId(), staff.getId(), today.minusDays(20), today.minusDays(6)));

        DashboardStats stats = service.getStats();

        assertEquals(new DashboardStats(2, 3, 2, 1, 1, 1), stats);
    }
}
