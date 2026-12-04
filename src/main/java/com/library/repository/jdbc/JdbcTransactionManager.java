package com.library.repository.jdbc;

import com.library.config.ConnectionPool;
import com.library.repository.TransactionManager;

import java.util.Objects;
import java.util.function.Supplier;

/**
 * {@link TransactionManager}'ın JDBC uygulaması. Transaction bağlantısını {@link ConnectionPool}
 * thread başına tutar; {@link AbstractJdbcRepository} aktif transaction varsa o bağlantıyı kullanır.
 *
 * <p>Thread'e bağlı çalıştığı için işin tamamı <b>aynı thread'de</b> yürütülmelidir (JavaFX'te
 * servis çağrıları arka plan thread'inde yapılacağından bu doğal olarak sağlanır).</p>
 */
public final class JdbcTransactionManager implements TransactionManager {

    private final ConnectionPool pool;

    /**
     * @param pool bağlantı havuzu
     */
    public JdbcTransactionManager(ConnectionPool pool) {
        this.pool = Objects.requireNonNull(pool, "pool");
    }

    @Override
    public <T> T inTransaction(Supplier<T> work) {
        Objects.requireNonNull(work, "work");
        if (pool.currentTransactionConnection().isPresent()) {
            return work.get();
        }
        pool.beginTransaction();
        T result;
        try {
            result = work.get();
        } catch (RuntimeException | Error e) {
            pool.rollbackTransaction();
            throw e;
        }
        pool.commitTransaction();
        return result;
    }
}
