package com.library.repository.jdbc;

import com.library.config.AppProperties;
import com.library.config.ConnectionPool;
import com.library.config.DatabaseConfig;
import com.library.config.DatabaseMigrator;
import com.library.domain.enums.CopyStatus;
import com.library.domain.exception.BusinessRuleException;
import com.library.domain.exception.NotFoundException;
import com.library.domain.model.Book;
import com.library.domain.model.BookCopy;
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
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Gerçek PostgreSQL üzerinde {@link JdbcBookCopyRepository} davranışını ve satır kilidiyle
 * eşzamanlı ödünç senaryosunu sınar (Docker gerekir; yoksa atlanır).
 */
@Testcontainers(disabledWithoutDocker = true)
class JdbcBookCopyRepositoryIT {

    @Container
    private static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16-alpine");

    private static ConnectionPool pool;
    private JdbcBookRepository books;
    private JdbcBookCopyRepository copies;
    private JdbcTransactionManager transactions;
    private Long bookId;

    @BeforeAll
    static void migrate() {
        pool = new ConnectionPool(new DatabaseConfig(
                POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword(),
                "BookCopyTestPool", 8, 1, 10_000, 0, 0, 0));
        new DatabaseMigrator(pool.getDataSource(),
                new AppProperties(new Properties(), Map.of(), new Properties(), Map.of())).migrate();
    }

    @AfterAll
    static void shutdown() {
        pool.close();
    }

    @BeforeEach
    void setUp() throws SQLException {
        try (Connection c = pool.getConnection(); Statement s = c.createStatement()) {
            s.execute("TRUNCATE books RESTART IDENTITY CASCADE");
        }
        transactions = new JdbcTransactionManager(pool);
        books = new JdbcBookRepository(pool, transactions);
        copies = new JdbcBookCopyRepository(pool);
        bookId = books.save(new Book("Test Kitabı")).getId();
    }

    @Test
    void save_newCopy_defaultsToAvailable_andAssignsIds() {
        BookCopy saved = copies.save(new BookCopy(bookId, "BC-1"));

        assertThat(saved.isNew()).isFalse();
        assertThat(saved.getCreatedAt()).isNotNull();
        BookCopy loaded = copies.findById(saved.getId()).orElseThrow();
        assertThat(loaded.getStatus()).isEqualTo(CopyStatus.AVAILABLE);
        assertThat(loaded.getBookId()).isEqualTo(bookId);
        assertThat(loaded.getShelfLocation()).isNull();
    }

    @Test
    void save_update_roundTripsStatusAndShelf() throws InterruptedException {
        BookCopy saved = copies.save(new BookCopy(bookId, "BC-1"));
        Thread.sleep(50);

        saved.setShelfLocation("A-12");
        saved.markLoaned();
        BookCopy updated = copies.save(saved);

        assertThat(updated.getUpdatedAt()).isAfter(updated.getCreatedAt());
        BookCopy reloaded = copies.findById(saved.getId()).orElseThrow();
        assertThat(reloaded.getStatus()).isEqualTo(CopyStatus.LOANED);
        assertThat(reloaded.getShelfLocation()).isEqualTo("A-12");
    }

    @Test
    void save_unknownId_throwsNotFoundException() {
        BookCopy ghost = new BookCopy(bookId, "BC-GHOST");
        ghost.setId(999_999L);

        assertThatThrownBy(() -> copies.save(ghost)).isInstanceOf(NotFoundException.class);
    }

    @Test
    void save_duplicateBarcode_throwsBusinessRuleException() {
        copies.save(new BookCopy(bookId, "BC-1"));

        assertThatThrownBy(() -> copies.save(new BookCopy(bookId, "BC-1")))
                .isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void save_unknownBook_throwsBusinessRuleException() {
        assertThatThrownBy(() -> copies.save(new BookCopy(999_999L, "BC-X")))
                .isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void findByBarcodeAndExistsByBarcode() {
        copies.save(new BookCopy(bookId, "BC-1"));

        assertThat(copies.findByBarcode("BC-1")).isPresent();
        assertThat(copies.existsByBarcode("BC-1")).isTrue();
        assertThat(copies.findByBarcode("bc-1")).isEmpty();
        assertThat(copies.existsByBarcode("YOK")).isFalse();
    }

    @Test
    void findAndCountByBookIdAndStatus() {
        copies.save(new BookCopy(bookId, "BC-1"));
        copies.save(new BookCopy(bookId, "BC-2"));
        BookCopy loaned = new BookCopy(bookId, "BC-3");
        loaned.markLoaned();
        copies.save(loaned);

        assertThat(copies.findByBookId(bookId)).hasSize(3);
        assertThat(copies.findByBookIdAndStatus(bookId, CopyStatus.AVAILABLE)).hasSize(2);
        assertThat(copies.countByBookIdAndStatus(bookId, CopyStatus.LOANED)).isEqualTo(1);
        assertThat(copies.countByBookIdAndStatus(bookId, CopyStatus.LOST)).isZero();
    }

    @Test
    void deleteBook_cascadesToCopies() {
        copies.save(new BookCopy(bookId, "BC-1"));

        books.deleteById(bookId);

        assertThat(copies.count()).isZero();
    }

    /**
     * İki thread aynı nüshayı aynı anda ödünç almaya çalışır. Satır kilidi sayesinde ikinci thread
     * birincinin commit'ini bekler, durumu LOANED görür ve BusinessRuleException alır: tam bir kazanan.
     */
    @Test
    void concurrentBorrow_withRowLock_hasExactlyOneWinner() throws Exception {
        Long copyId = copies.save(new BookCopy(bookId, "BC-RACE")).getId();
        int contenders = 4;
        ExecutorService executor = Executors.newFixedThreadPool(contenders);
        CountDownLatch start = new CountDownLatch(1);
        AtomicInteger winners = new AtomicInteger();
        AtomicInteger rejected = new AtomicInteger();
        List<Future<?>> futures = new ArrayList<>();
        try {
            for (int i = 0; i < contenders; i++) {
                futures.add(executor.submit(() -> {
                    start.await();
                    try {
                        transactions.runInTransaction(() -> {
                            BookCopy copy = copies.findByIdForUpdate(copyId).orElseThrow();
                            copy.markLoaned();
                            copies.save(copy);
                        });
                        winners.incrementAndGet();
                    } catch (BusinessRuleException e) {
                        rejected.incrementAndGet();
                    }
                    return null;
                }));
            }
            start.countDown();
            for (Future<?> future : futures) {
                future.get(30, TimeUnit.SECONDS);
            }
        } finally {
            executor.shutdownNow();
        }

        assertThat(winners.get()).isEqualTo(1);
        assertThat(rejected.get()).isEqualTo(contenders - 1);
        assertThat(copies.findById(copyId).orElseThrow().getStatus()).isEqualTo(CopyStatus.LOANED);
    }
}
