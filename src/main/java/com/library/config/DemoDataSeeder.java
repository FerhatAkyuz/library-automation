package com.library.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Objects;
import javax.sql.DataSource;

/**
 * Gösterim/geliştirme için örnek veri yükler (kategorili kitaplar, nüshalar, üyeler, ödünçler).
 *
 * <p>Yalnızca {@code seed.demo=true} (ortam değişkeni {@code LIBRARY_SEED_DEMO=true}) olduğunda ve
 * kitap tablosu <b>boşken</b> çalışır; mevcut veriye asla dokunmaz. Betik tek işlemde (transaction)
 * uygulanır: hata olursa hiçbir şey yazılmaz. Başarısızlık uygulamanın açılmasını engellemez, yalnızca
 * günlüğe yazılır. Gerçek (üretim) verisi için kullanılmamalıdır.</p>
 */
public final class DemoDataSeeder {

    static final String RESOURCE = "/seed/demo-data.sql";
    private static final Logger LOG = LoggerFactory.getLogger(DemoDataSeeder.class);

    private DemoDataSeeder() {
    }

    /**
     * Ayar açıksa ve veritabanında kitap yoksa örnek veriyi yükler.
     *
     * @param properties uygulama yapılandırması
     * @param dataSource veritabanı bağlantı kaynağı
     */
    public static void seedIfEnabled(AppProperties properties, DataSource dataSource) {
        Objects.requireNonNull(properties, "properties");
        Objects.requireNonNull(dataSource, "dataSource");
        if (!properties.getBoolean("seed.demo", false)) {
            return;
        }
        try {
            seed(dataSource);
        } catch (SQLException | RuntimeException e) {
            LOG.warn("Örnek veri yüklenemedi (uygulama normal şekilde açılıyor).", e);
        }
    }

    /**
     * @return veri yüklendiyse {@code true}; kitaplar zaten varsa {@code false}
     */
    static boolean seed(DataSource dataSource) throws SQLException {
        String script = readScript();
        try (Connection connection = dataSource.getConnection()) {
            connection.setAutoCommit(false);
            try (Statement statement = connection.createStatement()) {
                if (hasBooks(statement)) {
                    LOG.info("Örnek veri atlandı: kitap tablosu boş değil.");
                    connection.rollback();
                    return false;
                }
                statement.execute(script);
                connection.commit();
                LOG.info("Örnek veri yüklendi.");
                return true;
            } catch (SQLException | RuntimeException e) {
                connection.rollback();
                throw e;
            }
        }
    }

    private static boolean hasBooks(Statement statement) throws SQLException {
        try (ResultSet result = statement.executeQuery("SELECT EXISTS (SELECT 1 FROM books)")) {
            return result.next() && result.getBoolean(1);
        }
    }

    private static String readScript() {
        try (InputStream stream = DemoDataSeeder.class.getResourceAsStream(RESOURCE)) {
            if (stream == null) {
                throw new IllegalStateException("Örnek veri dosyası bulunamadı: " + RESOURCE);
            }
            return new String(stream.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException("Örnek veri dosyası okunamadı", e);
        }
    }
}
