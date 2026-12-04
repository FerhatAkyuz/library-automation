package com.library.repository.jdbc;

import com.library.config.AppProperties;
import com.library.config.ConnectionPool;
import com.library.config.DatabaseConfig;
import com.library.config.DatabaseMigrator;
import com.library.domain.exception.BusinessRuleException;
import com.library.domain.model.Category;
import com.library.domain.model.Publisher;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Map;
import java.util.Properties;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Gerçek PostgreSQL üzerinde transaction davranışını sınar: birden çok repository'nin tek
 * transaction'da atomik çalışması (Docker gerekir; yoksa atlanır).
 */
@Testcontainers(disabledWithoutDocker = true)
class JdbcTransactionManagerIT {

    @Container
    private static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16-alpine");

    private static ConnectionPool pool;
    private JdbcTransactionManager transactions;
    private JdbcPublisherRepository publishers;
    private JdbcCategoryRepository categories;

    @BeforeAll
    static void migrate() {
        pool = new ConnectionPool(new DatabaseConfig(
                POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword(),
                "TransactionTestPool", 3, 1, 5_000, 0, 0, 0));
        new DatabaseMigrator(pool.getDataSource(),
                new AppProperties(new Properties(), Map.of(), new Properties(), Map.of())).migrate();
    }

    @AfterAll
    static void shutdown() {
        pool.close();
    }

    @BeforeEach
    void setUp() throws SQLException {
        run("TRUNCATE books, publishers, categories RESTART IDENTITY CASCADE");
        transactions = new JdbcTransactionManager(pool);
        publishers = new JdbcPublisherRepository(pool);
        categories = new JdbcCategoryRepository(pool);
    }

    private static void run(String sql) throws SQLException {
        try (Connection c = pool.getConnection(); Statement s = c.createStatement()) {
            s.execute(sql);
        }
    }

    /** Transaction dışı, taze bir bağlantıyla yalnızca commit edilmiş kayıtları sayar. */
    private static long committedCount(String table) throws SQLException {
        try (Connection c = pool.getConnection(); Statement s = c.createStatement();
             ResultSet rs = s.executeQuery("SELECT count(*) FROM " + table)) {
            rs.next();
            return rs.getLong(1);
        }
    }

    @Test
    void success_commitsWritesOfMultipleRepositories() {
        transactions.runInTransaction(() -> {
            publishers.save(new Publisher("Yayınevi"));
            categories.save(new Category("Kategori"));
        });

        assertThat(publishers.count()).isEqualTo(1);
        assertThat(categories.count()).isEqualTo(1);
    }

    @Test
    void failure_rollsBackWritesOfAllRepositories() {
        assertThatThrownBy(() -> transactions.runInTransaction(() -> {
            publishers.save(new Publisher("Yayınevi"));
            categories.save(new Category("Kategori"));
            throw new IllegalStateException("boom");
        })).isInstanceOf(IllegalStateException.class).hasMessage("boom");

        assertThat(publishers.count()).isZero();
        assertThat(categories.count()).isZero();
    }

    @Test
    void databaseError_insideTransaction_rollsBackEarlierWrites() {
        categories.save(new Category("Var Olan"));

        assertThatThrownBy(() -> transactions.runInTransaction(() -> {
            publishers.save(new Publisher("Geri Alınacak"));
            categories.save(new Category("Var Olan"));
        })).isInstanceOf(BusinessRuleException.class);

        assertThat(publishers.count()).isZero();
    }

    @Test
    void uncommittedWrites_areVisibleInsideButNotOutsideTheTransaction() {
        transactions.runInTransaction(() -> {
            publishers.save(new Publisher("Görünmez"));

            assertThat(publishers.count()).isEqualTo(1);
            try {
                assertThat(committedCount("publishers")).isZero();
            } catch (SQLException e) {
                throw new IllegalStateException(e);
            }
        });

        assertThat(publishers.count()).isEqualTo(1);
    }

    @Test
    void nestedCall_joinsOuterTransaction_andOuterFailureRollsBackInnerWork() {
        assertThatThrownBy(() -> transactions.runInTransaction(() -> {
            transactions.runInTransaction(() -> publishers.save(new Publisher("İç İş")));
            assertThat(publishers.count()).isEqualTo(1);
            throw new IllegalStateException("dış transaction başarısız");
        })).isInstanceOf(IllegalStateException.class);

        assertThat(publishers.count()).isZero();
    }

    @Test
    void afterTransaction_noConnectionStaysBoundToThread_andPoolIsNotExhausted() {
        for (int i = 0; i < 10; i++) {
            assertThatThrownBy(() -> transactions.runInTransaction(() -> {
                publishers.save(new Publisher("Geçici"));
                throw new IllegalStateException("boom");
            })).isInstanceOf(IllegalStateException.class);
            assertThat(pool.currentTransactionConnection()).isEmpty();
        }

        transactions.runInTransaction(() -> publishers.save(new Publisher("Kalıcı")));

        assertThat(pool.currentTransactionConnection()).isEmpty();
        assertThat(publishers.count()).isEqualTo(1);
    }
}
