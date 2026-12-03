package com.library.repository.jdbc;

import com.library.config.ConnectionPool;
import com.library.domain.exception.BusinessRuleException;
import com.library.domain.exception.DataAccessException;
import com.library.domain.exception.NotFoundException;
import com.library.domain.model.Publisher;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.sql.Connection;
import java.sql.SQLException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Docker gerektirmeyen birim testi: bağlantı yönetimi ve hata çevirme mantığını sahte havuzla sınar.
 */
class AbstractJdbcRepositoryTest {

    /** Yalnızca soyut sınıfı örneklemek için en küçük alt sınıf. */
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

    private Connection connection;
    private TestRepository repository;

    @BeforeEach
    void setUp() {
        ConnectionPool pool = mock(ConnectionPool.class);
        connection = mock(Connection.class);
        when(pool.getConnection()).thenReturn(connection);
        repository = new TestRepository(pool);
    }

    @Test
    void execute_returnsResultAndClosesConnection() throws SQLException {
        String result = repository.execute("hata", c -> "tamam");

        assertThat(result).isEqualTo("tamam");
        verify(connection).close();
    }

    @Test
    void execute_closesConnectionEvenWhenWorkFails() throws SQLException {
        assertThatThrownBy(() -> repository.execute("hata", c -> {
            throw new SQLException("boom", "08006");
        })).isInstanceOf(DataAccessException.class);

        verify(connection).close();
    }

    @Test
    void uniqueViolation_becomesBusinessRuleExceptionWithCause() {
        SQLException cause = new SQLException("duplicate key", "23505");

        assertThatThrownBy(() -> repository.execute("hata", c -> {
            throw cause;
        })).isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("zaten kayıtlı")
                .hasCause(cause);
    }

    @Test
    void foreignKeyViolation_becomesBusinessRuleException() {
        assertThatThrownBy(() -> repository.execute("hata", c -> {
            throw new SQLException("fk violation", "23503");
        })).isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("ilişkili");
    }

    @Test
    void otherSqlErrors_becomeDataAccessExceptionWithFailureMessageAndCause() {
        SQLException cause = new SQLException("connection lost", "08006");

        assertThatThrownBy(() -> repository.execute("Yayınevi kaydedilemedi.", c -> {
            throw cause;
        })).isInstanceOf(DataAccessException.class)
                .hasMessage("Yayınevi kaydedilemedi.")
                .hasCause(cause);
    }

    @Test
    void appExceptionsFromWork_passThroughUnchanged() {
        NotFoundException original = new NotFoundException("Yayınevi", 42L);

        assertThatThrownBy(() -> repository.execute("hata", c -> {
            throw original;
        })).isSameAs(original);
    }
}
