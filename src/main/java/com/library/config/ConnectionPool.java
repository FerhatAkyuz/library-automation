package com.library.config;

import com.library.domain.exception.DataAccessException;
import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.Objects;
import java.util.Optional;
import javax.sql.DataSource;

/**
 * HikariCP üzerinde kurulu PostgreSQL bağlantı havuzu.
 *
 * <p><b>Neden havuz?</b> Her sorguda yeni veritabanı bağlantısı açmak yavaştır. Havuz,
 * bağlantıları baştan açıp tekrar tekrar kullandırır; bir bağlantı "kapatıldığında"
 * gerçekten kapanmaz, havuza geri döner.</p>
 *
 * <p><b>Singleton değil, tek örnek:</b> Sınıf statik global durum tutmaz. Uygulamanın başlangıç
 * noktasında ({@code AppContext}, sonraki adımlarda) <b>bir kez</b> oluşturulur ve ihtiyacı olan
 * repository'lere verilir (bağımlılık enjeksiyonu). Böylece testlerde başka bir veritabanına
 * bağlı ayrı bir örnek kurulabilir.</p>
 *
 * <p><b>Kullanım:</b> Bağlantı mutlaka try-with-resources ile alınmalıdır; aksi halde havuza
 * geri dönmez ve havuz tükenir:</p>
 * <pre>{@code
 * try (Connection connection = pool.getConnection()) {
 *     // sorgular
 * }
 * }</pre>
 *
 * <p>Hatalar {@link DataAccessException} olarak sarılır; üst katmanlar {@code java.sql}'e
 * bağımlı olmaz.</p>
 */
public final class ConnectionPool implements AutoCloseable {

    private static final Logger LOG = LoggerFactory.getLogger(ConnectionPool.class);
    private static final int VALIDATION_TIMEOUT_SECONDS = 2;

    private final HikariDataSource dataSource;

    /** Her thread'in (en fazla bir) açık transaction bağlantısı; havuz örneğine özgüdür. */
    private final ThreadLocal<Connection> transactionConnection = new ThreadLocal<>();

    /**
     * Havuzu başlatır ve veritabanına ilk bağlantıyı dener. Veritabanına ulaşılamıyorsa
     * uygulama hemen hata verir (fail-fast).
     *
     * @param config doğrulanmış havuz ayarları
     * @throws DataAccessException havuz başlatılamazsa (adres, şifre veya ağ sorunu)
     */
    public ConnectionPool(DatabaseConfig config) {
        Objects.requireNonNull(config, "config");

        HikariConfig hikari = new HikariConfig();
        hikari.setJdbcUrl(config.url());
        hikari.setUsername(config.username());
        hikari.setPassword(config.password());
        hikari.setPoolName(config.poolName());
        hikari.setMaximumPoolSize(config.maximumPoolSize());
        hikari.setMinimumIdle(config.minimumIdle());
        hikari.setConnectionTimeout(config.connectionTimeoutMs());
        hikari.setIdleTimeout(config.idleTimeoutMs());
        hikari.setMaxLifetime(config.maxLifetimeMs());
        hikari.setLeakDetectionThreshold(config.leakDetectionThresholdMs());

        try {
            this.dataSource = new HikariDataSource(hikari);
        } catch (RuntimeException e) {
            throw new DataAccessException(
                    "Veritabanı bağlantı havuzu başlatılamadı: " + config.url(), e);
        }
        LOG.info("Baglanti havuzu baslatildi: pool={}, maxSize={}, url={}",
                config.poolName(), config.maximumPoolSize(), config.url());
    }

    /**
     * Havuzdan bir bağlantı verir. Çağıran, bağlantıyı kullandıktan sonra kapatmalıdır
     * (try-with-resources); kapatma, bağlantıyı havuza geri verir.
     *
     * @return kullanıma hazır bağlantı
     * @throws DataAccessException bağlantı alınamazsa (zaman aşımı, havuz kapalı vb.)
     */
    public Connection getConnection() {
        try {
            return dataSource.getConnection();
        } catch (SQLException e) {
            throw new DataAccessException("Veritabanı bağlantısı alınamadı.", e);
        }
    }

    /**
     * Havuzu {@link DataSource} olarak verir. Flyway gibi kendi bağlantısını yöneten
     * kütüphaneler için kullanılır.
     *
     * @return havuzun veri kaynağı
     */
    public DataSource getDataSource() {
        return dataSource;
    }

    /**
     * Veritabanının şu an cevap verip vermediğini kontrol eder. Hata fırlatmaz.
     *
     * @return bağlantı alınıp doğrulanabildiyse {@code true}
     */
    public boolean isHealthy() {
        try (Connection connection = getConnection()) {
            return connection.isValid(VALIDATION_TIMEOUT_SECONDS);
        } catch (DataAccessException | SQLException e) {
            LOG.warn("Veritabani saglik kontrolu basarisiz: {}", e.getMessage());
            return false;
        }
    }

    /**
     * Çağıran thread'in açık bir transaction'ı varsa onun bağlantısını verir. Repository'ler
     * işlerini bu bağlantıda çalıştırarak transaction'a katılır. Bu bağlantı <b>kapatılmamalıdır</b>;
     * transaction sonunda havuza {@link #commitTransaction()} veya {@link #rollbackTransaction()}
     * geri verir.
     *
     * <p>Not: {@link #getConnection()} her zaman yeni, bağımsız bir bağlantı verir; transaction'a
     * katılım yalnızca bu metot üzerinden olur.</p>
     *
     * @return thread'in transaction bağlantısı; transaction yoksa boş
     */
    public Optional<Connection> currentTransactionConnection() {
        return Optional.ofNullable(transactionConnection.get());
    }

    /**
     * Çağıran thread için yeni bir transaction başlatır (otomatik commit kapatılır).
     * Genellikle doğrudan değil, {@code TransactionManager} üzerinden kullanılır.
     *
     * @throws IllegalStateException thread'in zaten açık bir transaction'ı varsa
     * @throws DataAccessException   transaction başlatılamazsa
     */
    public void beginTransaction() {
        if (transactionConnection.get() != null) {
            throw new IllegalStateException("Bu thread'de zaten açık bir transaction var.");
        }
        Connection connection = getConnection();
        try {
            connection.setAutoCommit(false);
        } catch (SQLException e) {
            closeQuietly(connection);
            throw new DataAccessException("Transaction başlatılamadı.", e);
        }
        transactionConnection.set(connection);
    }

    /**
     * Thread'in açık transaction'ını commit eder, bağlantıyı havuza geri verir ve transaction'ı
     * sonlandırır. Commit başarısız olursa geri alma denenir ve {@link DataAccessException} fırlatılır.
     *
     * @throws IllegalStateException thread'in açık transaction'ı yoksa
     * @throws DataAccessException   commit başarısız olursa
     */
    public void commitTransaction() {
        Connection connection = transactionConnection.get();
        if (connection == null) {
            throw new IllegalStateException("Bu thread'de açık bir transaction yok.");
        }
        try {
            connection.commit();
        } catch (SQLException e) {
            rollbackQuietly(connection);
            throw new DataAccessException("Transaction commit edilemedi.", e);
        } finally {
            endTransaction(connection);
        }
    }

    /**
     * Thread'in açık transaction'ını geri alır, bağlantıyı havuza geri verir ve transaction'ı
     * sonlandırır. Açık transaction yoksa hiçbir şey yapmaz ve hata fırlatmaz (böylece hata
     * işleyicilerinde güvenle çağrılabilir).
     */
    public void rollbackTransaction() {
        Connection connection = transactionConnection.get();
        if (connection == null) {
            return;
        }
        try {
            rollbackQuietly(connection);
        } finally {
            endTransaction(connection);
        }
    }

    private void endTransaction(Connection connection) {
        transactionConnection.remove();
        try {
            connection.setAutoCommit(true);
        } catch (SQLException e) {
            LOG.warn("Otomatik commit geri acilamadi: {}", e.getMessage());
        }
        closeQuietly(connection);
    }

    private static void rollbackQuietly(Connection connection) {
        try {
            connection.rollback();
        } catch (SQLException e) {
            LOG.warn("Transaction geri alinamadi: {}", e.getMessage());
        }
    }

    private static void closeQuietly(Connection connection) {
        try {
            connection.close();
        } catch (SQLException e) {
            LOG.warn("Baglanti kapatilamadi: {}", e.getMessage());
        }
    }

    /**
     * Havuzu ve içindeki tüm bağlantıları kapatır. Birden çok kez çağrılabilir.
     */
    @Override
    public void close() {
        if (!dataSource.isClosed()) {
            dataSource.close();
            LOG.info("Baglanti havuzu kapatildi.");
        }
    }
}
