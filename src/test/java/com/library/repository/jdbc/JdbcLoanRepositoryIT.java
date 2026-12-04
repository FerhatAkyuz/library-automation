package com.library.repository.jdbc;

import com.library.config.AppProperties;
import com.library.config.ConnectionPool;
import com.library.config.DatabaseConfig;
import com.library.config.DatabaseMigrator;
import com.library.domain.exception.BusinessRuleException;
import com.library.domain.exception.NotFoundException;
import com.library.domain.model.Loan;
import com.library.domain.enums.LoanStatus;
import com.library.domain.model.Member;
import com.library.domain.enums.MembershipType;
import com.library.repository.MemberRepository;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Properties;

import static org.junit.jupiter.api.Assertions.*;

@Testcontainers(disabledWithoutDocker = true)
class JdbcLoanRepositoryIT {

    @Container
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16-alpine")
            .withDatabaseName("test")
            .withUsername("test")
            .withPassword("test");

    private static ConnectionPool pool;
    private static MemberRepository memberRepository;
    private static JdbcLoanRepository loanRepository;

    @BeforeAll
    static void setUpClass() {
        DatabaseConfig config = new DatabaseConfig(
                POSTGRES.getJdbcUrl(),
                POSTGRES.getUsername(),
                POSTGRES.getPassword(),
                "LoanRepoTestPool",
                3, 1, 5_000, 0, 0, 0
        );
        pool = new ConnectionPool(config);
        new DatabaseMigrator(pool.getDataSource(),
                new AppProperties(new Properties(), Map.of(), new Properties(), Map.of())).migrate();
        memberRepository = new JdbcMemberRepository(pool);
        loanRepository = new JdbcLoanRepository(pool);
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

    private Long insertUser(String username) throws SQLException {
        String sql = "INSERT INTO users (username, password_hash, full_name, role, active) "
                + "VALUES (?, 'hash123', 'Gorevli Kullanici', 'LIBRARIAN'::role_enum, true) RETURNING id";
        try (Connection conn = pool.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, username);
            return executeAndGetId(ps);
        }
    }

    private Long insertBookCopy(String barcode) throws SQLException {
        Long bookId;
        try (Connection conn = pool.getConnection();
             PreparedStatement ps = conn.prepareStatement(
                     "INSERT INTO books (title, language, page_count) VALUES ('Clean Code', 'tr', 450) RETURNING id")) {
            bookId = executeAndGetId(ps);
        }
        try (Connection conn = pool.getConnection();
             PreparedStatement ps = conn.prepareStatement(
                     "INSERT INTO book_copies (book_id, barcode, shelf_location, status) "
                             + "VALUES (?, ?, 'A-01', 'AVAILABLE'::copy_status_enum) RETURNING id")) {
            ps.setLong(1, bookId);
            ps.setString(2, barcode);
            return executeAndGetId(ps);
        }
    }

    private static Long executeAndGetId(PreparedStatement ps) throws SQLException {
        try (ResultSet rs = ps.executeQuery()) {
            rs.next();
            return rs.getLong(1);
        }
    }

    @Test
    void saveAndFindQueries_workWithPostgresEnumAndTimestamps() throws SQLException {
        Long userId = insertUser("librarian1");
        Long copyId = insertBookCopy("BC-1001");
        Member member = memberRepository.save(new Member("M-100", "Elif Demir", "elif@example.com", MembershipType.STUDENT));

        LocalDate loanDate = LocalDate.of(2026, 11, 1);
        LocalDate dueDate = LocalDate.of(2026, 11, 15);
        Loan saved = loanRepository.save(new Loan(member.getId(), copyId, userId, loanDate, dueDate));

        assertNotNull(saved.getId());
        assertNotNull(saved.getCreatedAt());
        assertEquals(LoanStatus.ACTIVE, saved.getStatus());

        Optional<Loan> byId = loanRepository.findById(saved.getId());
        assertTrue(byId.isPresent());
        assertEquals(member.getId(), byId.get().getMemberId());
        assertEquals(copyId, byId.get().getCopyId());
        assertEquals(userId, byId.get().getProcessedBy());
        assertEquals(loanDate, byId.get().getLoanDate());
        assertEquals(dueDate, byId.get().getDueDate());

        Optional<Loan> activeByCopy = loanRepository.findActiveByCopyId(copyId);
        assertTrue(activeByCopy.isPresent());
        assertEquals(saved.getId(), activeByCopy.get().getId());

        List<Loan> byMember = loanRepository.findByMemberId(member.getId());
        assertEquals(1, byMember.size());

        List<Loan> activeLoans = loanRepository.findByStatus(LoanStatus.ACTIVE);
        assertEquals(1, activeLoans.size());
    }

    @Test
    void findOverdue_returnsOnlyUnreturnedLoansPastDueDate() throws SQLException {
        Long userId = insertUser("librarian2");
        Long copy1 = insertBookCopy("BC-2001");
        Long copy2 = insertBookCopy("BC-2002");
        Long copy3 = insertBookCopy("BC-2003");
        Member member = memberRepository.save(new Member("M-200", "Mert Kaya", "mert@example.com", MembershipType.STANDARD));

        LocalDate asOfDate = LocalDate.of(2026, 11, 20);

        Loan overdueLoan = loanRepository.save(
                new Loan(member.getId(), copy1, userId, LocalDate.of(2026, 10, 1), LocalDate.of(2026, 10, 15)));

        Loan futureLoan = loanRepository.save(
                new Loan(member.getId(), copy2, userId, LocalDate.of(2026, 11, 15), LocalDate.of(2026, 11, 30)));
        assertNotNull(futureLoan.getId());

        Loan returnedOverdueLoan = loanRepository.save(
                new Loan(member.getId(), copy3, userId, LocalDate.of(2026, 10, 1), LocalDate.of(2026, 10, 10)));
        returnedOverdueLoan.markReturned(LocalDate.of(2026, 10, 12));
        loanRepository.save(returnedOverdueLoan);

        List<Loan> overdue = loanRepository.findOverdue(asOfDate);
        assertEquals(1, overdue.size());
        assertEquals(overdueLoan.getId(), overdue.get(0).getId());
    }

    @Test
    void secondActiveLoanForSameCopy_violatesPartialUniqueIndex() throws SQLException {
        Long userId = insertUser("librarian3");
        Long copyId = insertBookCopy("BC-3001");
        Member m1 = memberRepository.save(new Member("M-301", "Uye Bir", "u1@example.com", MembershipType.STUDENT));
        Member m2 = memberRepository.save(new Member("M-302", "Uye Iki", "u2@example.com", MembershipType.TEACHER));

        loanRepository.save(new Loan(m1.getId(), copyId, userId, LocalDate.of(2026, 11, 1), LocalDate.of(2026, 11, 15)));
        Loan duplicateActive = new Loan(m2.getId(), copyId, userId, LocalDate.of(2026, 11, 2), LocalDate.of(2026, 11, 16));

        assertThrows(BusinessRuleException.class, () -> loanRepository.save(duplicateActive));
    }

    @Test
    void updateNonExistentLoan_throwsNotFoundException() throws SQLException {
        Long userId = insertUser("librarian4");
        Long copyId = insertBookCopy("BC-4001");
        Member member = memberRepository.save(new Member("M-401", "Uye Dort", "u4@example.com", MembershipType.STANDARD));

        Loan ghost = new Loan(member.getId(), copyId, userId, LocalDate.of(2026, 11, 1), LocalDate.of(2026, 11, 15));
        ghost.setId(999999L);

        assertThrows(NotFoundException.class, () -> loanRepository.save(ghost));
    }
}