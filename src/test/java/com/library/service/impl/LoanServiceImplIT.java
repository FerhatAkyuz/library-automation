package com.library.service.impl;

import com.library.config.AppProperties;
import com.library.config.ConnectionPool;
import com.library.config.DatabaseConfig;
import com.library.config.DatabaseMigrator;
import com.library.domain.exception.BusinessRuleException;
import com.library.domain.exception.NotFoundException;
import com.library.domain.exception.ValidationException;
import com.library.domain.model.Loan;
import com.library.domain.enums.LoanStatus;
import com.library.domain.model.Member;
import com.library.domain.enums.MembershipType;
import com.library.domain.enums.CopyStatus;
import com.library.domain.enums.Role;
import com.library.security.AuthenticatedUser;
import com.library.security.Authorizer;
import com.library.security.SessionContext;
import com.library.repository.jdbc.JdbcBookCopyRepository;
import com.library.repository.jdbc.JdbcLoanRepository;
import com.library.repository.jdbc.JdbcMemberRepository;
import com.library.repository.jdbc.JdbcTransactionManager;
import com.library.service.LoanService;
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
import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.Map;
import java.util.Properties;

import static org.junit.jupiter.api.Assertions.*;

@Testcontainers(disabledWithoutDocker = true)
class LoanServiceImplIT {

    @Container
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16-alpine")
            .withDatabaseName("test")
            .withUsername("test")
            .withPassword("test");

    private static ConnectionPool pool;
    private static JdbcMemberRepository memberRepository;
    private static JdbcLoanRepository loanRepository;
    private static JdbcBookCopyRepository bookCopyRepository;
    private static LoanService loanService;
    private static final SessionContext SESSION = new SessionContext();

    @BeforeAll
    static void setUpClass() {
        DatabaseConfig config = new DatabaseConfig(
                POSTGRES.getJdbcUrl(),
                POSTGRES.getUsername(),
                POSTGRES.getPassword(),
                "LoanServiceTestPool",
                8, 1, 10_000, 0, 0, 0
        );
        pool = new ConnectionPool(config);
        new DatabaseMigrator(pool.getDataSource(),
                new AppProperties(new Properties(), Map.of(), new Properties(), Map.of())).migrate();
        memberRepository = new JdbcMemberRepository(pool);
        loanRepository = new JdbcLoanRepository(pool);
        bookCopyRepository = new JdbcBookCopyRepository(pool);
        JdbcTransactionManager txManager = new JdbcTransactionManager(pool);
        loanService = new LoanServiceImpl(loanRepository, memberRepository, bookCopyRepository, txManager, Clock.systemDefaultZone(), new Authorizer(SESSION));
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
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                Long id = rs.getLong(1);
                SESSION.start(new AuthenticatedUser(id, username, "Görevli Kullanici", Role.LIBRARIAN));
                return id;
            }
        }
    }

    private Long insertBookCopy(String barcode) throws SQLException {
        Long bookId;
        try (Connection conn = pool.getConnection();
             PreparedStatement ps = conn.prepareStatement(
                     "INSERT INTO books (title, language, page_count) VALUES ('Effective Java', 'tr', 416) RETURNING id")) {
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                bookId = rs.getLong(1);
            }
        }
        try (Connection conn = pool.getConnection();
             PreparedStatement ps = conn.prepareStatement(
                     "INSERT INTO book_copies (book_id, barcode, shelf_location, status) "
                             + "VALUES (?, ?, 'B-02', 'AVAILABLE'::copy_status_enum) RETURNING id")) {
            ps.setLong(1, bookId);
            ps.setString(2, barcode);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getLong(1);
            }
        }
    }

    private CopyStatus copyStatus(Long copyId) {
        return bookCopyRepository.findById(copyId).orElseThrow().getStatus();
    }

    private void setCopyStatus(Long copyId, String status) throws SQLException {
        try (Connection conn = pool.getConnection();
             PreparedStatement ps = conn.prepareStatement(
                     "UPDATE book_copies SET status = ?::copy_status_enum WHERE id = ?")) {
            ps.setString(1, status);
            ps.setLong(2, copyId);
            ps.executeUpdate();
        }
    }

    @Test
    void borrowRenewAndReturn_lifecyclePersistsInPostgres() throws SQLException {
        Long userId = insertUser("staff1");
        Long copyId = insertBookCopy("BC-5001");
        Member member = memberRepository.save(new Member("M-501", "Can Yilmaz", "can@example.com", MembershipType.STUDENT));

        LocalDate loanDate = LocalDate.of(2026, 11, 1);
        LocalDate dueDate = LocalDate.of(2026, 11, 15);

        Loan borrowed = loanService.borrowCopy(member.getId(), copyId, loanDate, dueDate);
        assertNotNull(borrowed.getId());
        assertEquals(LoanStatus.ACTIVE, borrowed.getStatus());
        assertEquals(CopyStatus.LOANED, copyStatus(copyId));
        assertEquals(userId, borrowed.getProcessedBy());

        Loan renewed = loanService.renewLoan(borrowed.getId(), LocalDate.of(2026, 11, 25));
        assertEquals(1, renewed.getRenewCount());
        assertEquals(LocalDate.of(2026, 11, 25), renewed.getDueDate());

        Loan returned = loanService.returnLoan(borrowed.getId(), LocalDate.of(2026, 11, 10));
        assertEquals(LoanStatus.RETURNED, returned.getStatus());
        assertEquals(LocalDate.of(2026, 11, 10), returned.getReturnDate());
        assertTrue(loanRepository.findActiveByCopyId(copyId).isEmpty());
        assertEquals(CopyStatus.AVAILABLE, copyStatus(copyId));
    }

    @Test
    void borrowCopy_rejectsInactiveMemberAndRollsBackWithoutPartialRow() throws SQLException {
        Long userId = insertUser("staff2");
        Long copyId = insertBookCopy("BC-5002");
        Member passiveMember = memberRepository.save(new Member("M-502", "Pasif Uye", "pasif@example.com", MembershipType.STANDARD));
        passiveMember.setActive(false);
        memberRepository.save(passiveMember);

        assertThrows(BusinessRuleException.class, () ->
                loanService.borrowCopy(passiveMember.getId(), copyId,
                        LocalDate.of(2026, 11, 1), LocalDate.of(2026, 11, 15)));

        assertTrue(loanRepository.findByMemberId(passiveMember.getId()).isEmpty());
        assertTrue(loanRepository.findActiveByCopyId(copyId).isEmpty());
        assertEquals(CopyStatus.AVAILABLE, copyStatus(copyId));
    }

    @Test
    void borrowCopy_rejectsDuplicateActiveLoanOnSameCopy() throws SQLException {
        Long userId = insertUser("staff3");
        Long copyId = insertBookCopy("BC-5003");
        Member m1 = memberRepository.save(new Member("M-503", "Uye A", "a@example.com", MembershipType.STUDENT));
        Member m2 = memberRepository.save(new Member("M-504", "Uye B", "b@example.com", MembershipType.TEACHER));

        loanService.borrowCopy(m1.getId(), copyId, LocalDate.of(2026, 11, 1), LocalDate.of(2026, 11, 15));

        assertThrows(BusinessRuleException.class, () ->
                loanService.borrowCopy(m2.getId(), copyId, LocalDate.of(2026, 11, 2), LocalDate.of(2026, 11, 16)));

        assertEquals(1, loanRepository.findByCopyId(copyId).size());
        assertEquals(CopyStatus.LOANED, copyStatus(copyId));
    }

    @Test
    void borrowCopy_rejectsUnavailableCopyAndLeavesNoLoan() throws SQLException {
        Long userId = insertUser("staff5");
        Long copyId = insertBookCopy("BC-5005");
        setCopyStatus(copyId, "LOST");
        Member member = memberRepository.save(new Member("M-506", "Uye D", "d@example.com", MembershipType.STANDARD));

        assertThrows(BusinessRuleException.class, () ->
                loanService.borrowCopy(member.getId(), copyId,
                        LocalDate.of(2026, 11, 1), LocalDate.of(2026, 11, 15)));

        assertTrue(loanRepository.findByCopyId(copyId).isEmpty());
        assertEquals(CopyStatus.LOST, copyStatus(copyId));
    }

    @Test
    void borrowCopy_unknownCopy_throwsNotFoundAndLeavesNoLoan() throws SQLException {
        Long userId = insertUser("staff6");
        Member member = memberRepository.save(new Member("M-507", "Uye E", "e@example.com", MembershipType.STANDARD));

        assertThrows(NotFoundException.class, () ->
                loanService.borrowCopy(member.getId(), 987654L,
                        LocalDate.of(2026, 11, 1), LocalDate.of(2026, 11, 15)));

        assertTrue(loanRepository.findByMemberId(member.getId()).isEmpty());
    }

    @Test
    void returnLoan_twice_secondCallRejectedAndCopyStaysAvailable() throws SQLException {
        Long userId = insertUser("staff7");
        Long copyId = insertBookCopy("BC-5007");
        Member member = memberRepository.save(new Member("M-508", "Uye F", "f@example.com", MembershipType.STANDARD));
        Loan loan = loanService.borrowCopy(member.getId(), copyId,
                LocalDate.of(2026, 11, 1), LocalDate.of(2026, 11, 15));

        loanService.returnLoan(loan.getId(), LocalDate.of(2026, 11, 5));

        assertThrows(BusinessRuleException.class, () ->
                loanService.returnLoan(loan.getId(), LocalDate.of(2026, 11, 6)));
        assertEquals(CopyStatus.AVAILABLE, copyStatus(copyId));
    }

    @Test
    void borrowCopy_concurrentRequestsForSameCopy_exactlyOneSucceeds() throws Exception {
        int contenders = 5;
        Long userId = insertUser("staff8");
        Long copyId = insertBookCopy("BC-5008");
        List<Long> memberIds = new ArrayList<>();
        for (int i = 0; i < contenders; i++) {
            memberIds.add(memberRepository.save(new Member("M-6" + i, "Yarisan " + i,
                    "y" + i + "@example.com", MembershipType.STANDARD)).getId());
        }

        CountDownLatch ready = new CountDownLatch(contenders);
        CountDownLatch go = new CountDownLatch(1);
        ExecutorService executor = Executors.newFixedThreadPool(contenders);
        try {
            List<Future<Boolean>> results = new ArrayList<>();
            for (Long memberId : memberIds) {
                Callable<Boolean> task = () -> {
                    ready.countDown();
                    go.await();
                    try {
                        loanService.borrowCopy(memberId, copyId,
                                LocalDate.of(2026, 11, 1), LocalDate.of(2026, 11, 15));
                        return true;
                    } catch (BusinessRuleException expected) {
                        return false;
                    }
                };
                results.add(executor.submit(task));
            }
            ready.await();
            go.countDown();

            int successes = 0;
            for (Future<Boolean> result : results) {
                if (result.get()) {
                    successes++;
                }
            }
            assertEquals(1, successes, "Aynı nüshayı yalnızca bir istek ödünç alabilmeli");
        } finally {
            executor.shutdownNow();
        }

        assertEquals(1, loanRepository.findByCopyId(copyId).size());
        assertEquals(CopyStatus.LOANED, copyStatus(copyId));
    }

    @Test
    void renewLoan_rejectsEarlierDueDateAndPreservesState() throws SQLException {
        Long userId = insertUser("staff4");
        Long copyId = insertBookCopy("BC-5004");
        Member member = memberRepository.save(new Member("M-505", "Uye C", "c@example.com", MembershipType.STANDARD));

        Loan loan = loanService.borrowCopy(member.getId(), copyId,
                LocalDate.of(2026, 11, 1), LocalDate.of(2026, 11, 15));

        assertThrows(ValidationException.class, () ->
                loanService.renewLoan(loan.getId(), LocalDate.of(2026, 11, 10)));

        Loan current = loanService.getById(loan.getId());
        assertEquals(0, current.getRenewCount());
        assertEquals(LocalDate.of(2026, 11, 15), current.getDueDate());
    }

    @Test
    void getById_throwsNotFoundExceptionForUnknownId() {
        assertThrows(NotFoundException.class, () -> loanService.getById(888888L));
    }
}