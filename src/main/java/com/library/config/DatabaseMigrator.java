package com.library.config;

import com.library.domain.exception.DataAccessException;
import org.flywaydb.core.Flyway;
import org.flywaydb.core.api.FlywayException;
import org.flywaydb.core.api.output.MigrateResult;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Objects;
import javax.sql.DataSource;

/**
 * Veritabanı şemasını Flyway ile en son sürüme getirir.
 *
 * <p>{@code src/main/resources/db/migration} altındaki {@code V1__...sql}, {@code V2__...sql}
 * dosyalarını sürüm sırasıyla, her biri yalnızca <b>bir kez</b> uygular. Uygulananlar veritabanındaki
 * {@code flyway_schema_history} tablosunda tutulur. Uygulanmış bir dosya sonradan değiştirilirse
 * Flyway checksum farkını yakalar ve hata verir; bu yüzden her şema değişikliği yeni bir migration
 * dosyası olur.</p>
 *
 * <p>Davranış şu ayarlarla yönetilir (bkz. {@code application.properties}):
 * {@code flyway.enabled}, {@code flyway.locations}, {@code flyway.baseline-on-migrate},
 * {@code flyway.validate-on-migrate}.</p>
 *
 * <p>Sınıf, bağlantıyı kendisi açmaz; {@link ConnectionPool#getDataSource()} gibi dışarıdan verilen
 * bir {@link DataSource} kullanır (bağımlılık enjeksiyonu).</p>
 */
public final class DatabaseMigrator {

    private static final Logger LOG = LoggerFactory.getLogger(DatabaseMigrator.class);

    private final DataSource dataSource;
    private final boolean enabled;
    private final String location;
    private final boolean baselineOnMigrate;
    private final boolean validateOnMigrate;

    /**
     * @param dataSource migration'ların çalıştırılacağı veri kaynağı
     * @param properties {@code flyway.*} ayarlarının okunacağı ayar okuyucu
     * @throws IllegalStateException bir ayar geçersizse
     */
    public DatabaseMigrator(DataSource dataSource, AppProperties properties) {
        this.dataSource = Objects.requireNonNull(dataSource, "dataSource");
        Objects.requireNonNull(properties, "properties");
        this.enabled = properties.getBoolean("flyway.enabled", true);
        this.location = properties.getString("flyway.locations", "classpath:db/migration");
        this.baselineOnMigrate = properties.getBoolean("flyway.baseline-on-migrate", false);
        this.validateOnMigrate = properties.getBoolean("flyway.validate-on-migrate", true);
    }

    /**
     * Bekleyen tüm migration'ları uygular. Bekleyen yoksa hiçbir şey yapmaz (idempotent).
     *
     * @return bu çağrıda uygulanan migration sayısı; {@code flyway.enabled=false} ise 0
     * @throws DataAccessException migration başarısız olursa (SQL hatası, checksum farkı vb.)
     */
    public int migrate() {
        if (!enabled) {
            LOG.info("Flyway devre disi (flyway.enabled=false); migration atlandi.");
            return 0;
        }
        try {
            Flyway flyway = Flyway.configure()
                    .dataSource(dataSource)
                    .locations(location)
                    .baselineOnMigrate(baselineOnMigrate)
                    .validateOnMigrate(validateOnMigrate)
                    .load();
            MigrateResult result = flyway.migrate();
            LOG.info("Migration tamamlandi: {} yeni migration uygulandi, sema surumu={}",
                    result.migrationsExecuted, result.targetSchemaVersion);
            return result.migrationsExecuted;
        } catch (FlywayException e) {
            throw new DataAccessException(
                    "Veritabanı migration işlemi başarısız oldu: " + e.getMessage(), e);
        }
    }
}
