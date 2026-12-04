package com.library.repository.jdbc;

import com.library.config.ConnectionPool;
import com.library.domain.exception.BusinessRuleException;
import com.library.domain.model.Publisher;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Docker gerektirmeyen birim testi: açık transaction varken {@code execute()} davranışı.
 */
class AbstractJdbcRepositoryTransactionTest {

    private static final class TestRepository extends AbstractJdbcRepository<Publisher> {
        TestRepository(ConnectionPool pool) {
            super(pool, "publishers", "Yayınevi", rs -> new Publisher());
        }

        @Override
        protected Publisher insert(Connection connection, Publisher entity) {
            return entity;
        }

        @Override
        protected Publisher update(Connection connection, Publisher entity) {
            return entity;
        }
    }

    private ConnectionPool pool;
    private Connection transactionConnection;
    private TestRepository repository;

    @BeforeEach
    void setUp() {
        pool = mock(ConnectionPool.class);
        transactionConnection = mock(Connection.class);
        when(pool.currentTransactionConnection()).thenReturn(Optional.of(transactionConnection));
        repository = new TestRepository(pool);
    }

    @Test
    void execute_usesTransactionConnection_andDoesNotCloseItOrAskPoolForAnother() throws SQLException {
        Connection used = repository.execute("hata", c -> c);

        assertThat(used).isSameAs(transactionConnection);
        verify(transactionConnection, never()).close();
        verify(pool, never()).getConnection();
    }

    @Test
    void execute_insideTransaction_stillTranslatesSqlErrors_withoutClosingConnection() throws SQLException {
        assertThatThrownBy(() -> repository.execute("hata", c -> {
            throw new SQLException("duplicate key", "23505");
        })).isInstanceOf(BusinessRuleException.class);

        verify(transactionConnection, never()).close();
    }
}
