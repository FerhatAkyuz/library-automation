package com.library.repository.jdbc;

import com.library.config.ConnectionPool;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;

import java.sql.Connection;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Docker gerektirmeyen birim testi: transaction yaşam döngüsü (başlat, commit, rollback, katıl).
 */
class JdbcTransactionManagerTest {

    private ConnectionPool pool;
    private JdbcTransactionManager manager;

    @BeforeEach
    void setUp() {
        pool = mock(ConnectionPool.class);
        when(pool.currentTransactionConnection()).thenReturn(Optional.empty());
        manager = new JdbcTransactionManager(pool);
    }

    @Test
    void success_beginsThenCommits_andReturnsResult() {
        String result = manager.inTransaction(() -> "tamam");

        assertThat(result).isEqualTo("tamam");
        InOrder order = inOrder(pool);
        order.verify(pool).beginTransaction();
        order.verify(pool).commitTransaction();
        verify(pool, never()).rollbackTransaction();
    }

    @Test
    void runtimeException_rollsBackAndRethrowsSameInstance() {
        IllegalStateException boom = new IllegalStateException("boom");

        assertThatThrownBy(() -> manager.inTransaction(() -> {
            throw boom;
        })).isSameAs(boom);

        InOrder order = inOrder(pool);
        order.verify(pool).beginTransaction();
        order.verify(pool).rollbackTransaction();
        verify(pool, never()).commitTransaction();
    }

    @Test
    void error_alsoRollsBack() {
        assertThatThrownBy(() -> manager.inTransaction(() -> {
            throw new AssertionError("ciddi hata");
        })).isInstanceOf(AssertionError.class);

        verify(pool).rollbackTransaction();
        verify(pool, never()).commitTransaction();
    }

    @Test
    void existingTransaction_isJoined_withoutBeginOrCommit() {
        when(pool.currentTransactionConnection()).thenReturn(Optional.of(mock(Connection.class)));

        String result = manager.inTransaction(() -> "icteki is");

        assertThat(result).isEqualTo("icteki is");
        verify(pool, never()).beginTransaction();
        verify(pool, never()).commitTransaction();
        verify(pool, never()).rollbackTransaction();
    }

    @Test
    void runInTransaction_executesTheRunnable() {
        AtomicBoolean ran = new AtomicBoolean(false);

        manager.runInTransaction(() -> ran.set(true));

        assertThat(ran).isTrue();
        verify(pool).commitTransaction();
    }
}
