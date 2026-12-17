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
 * <p>Yalnızca {@code seed.demo=true} (ortam değişkeni {@code LIBRARY_SEED_DEMO=true}) olduğunda çalışır.
 * Temel katalog yalnızca kitap tablosu <b>boşken</b> yüklenir; "Modern Klasikler" serisi ise kategori
 * henüz yoksa eklenir (daha önce örnek veri yüklenmiş veritabanlarına da gelir). Mevcut veriye dokunmaz. Betik tek işlemde (transaction)
 * uygulanır: hata olursa hiçbir şey yazılmaz. Başarısızlık uygulamanın açılmasını engellemez, yalnızca
 * günlüğe yazılır. Gerçek (üretim) verisi için kullanılmamalıdır.</p>
 */
public final class DemoDataSeeder {

    static final String RESOURCE = "/seed/demo-data.sql";
    static final String MODERN_CLASSICS_RESOURCE = "/seed/modern-classics.sql";
    private static final String BOOKS_EXIST = "SELECT EXISTS (SELECT 1 FROM books)";
    private static final String MODERN_CLASSICS_EXIST =
            "SELECT EXISTS (SELECT 1 FROM categories WHERE name = 'Modern Klasikler')";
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
            seedModernClassics(dataSource);
        } catch (SQLException | RuntimeException e) {
            LOG.warn("Örnek veri yüklenemedi (uygulama normal şekilde açılıyor).", e);
        }
    }

    /**
     * @return temel katalog yüklendiyse {@code true}; kitaplar zaten varsa {@code false}
     */
    static boolean seed(DataSource dataSource) throws SQLException {
        return run(dataSource, RESOURCE, BOOKS_EXIST, "Temel örnek veri");
    }

    /**
     * @return "Modern Klasikler" serisi eklendiyse {@code true}; kategori zaten varsa {@code false}
     */
    static boolean seedModernClassics(DataSource dataSource) throws SQLException {
        return run(dataSource, MODERN_CLASSICS_RESOURCE, MODERN_CLASSICS_EXIST, "Modern Klasikler serisi");
    }

    /** {@code skipIfTrueSql} true döndürürse atlar; aksi halde betiği tek işlemde uygular. */
    private static boolean run(DataSource dataSource, String resource, String skipIfTrueSql, String label)
            throws SQLException {
        String script = readScript(resource);
        try (Connection connection = dataSource.getConnection()) {
            connection.setAutoCommit(false);
            try (Statement statement = connection.createStatement()) {
                if (isTrue(statement, skipIfTrueSql)) {
                    LOG.info("{} atlandı: zaten var.", label);
                    connection.rollback();
                    return false;
                }
                // Toplu örnek veri denetim günlüğünü şişirmesin (V2 tetikleyicileri bu ayarı okur).
                statement.execute("SET LOCAL library.audit = 'off'");
                statement.execute(script);
                connection.commit();
                LOG.info("{} yüklendi.", label);
                return true;
            } catch (SQLException | RuntimeException e) {
                connection.rollback();
                throw e;
            }
        }
    }

    private static boolean isTrue(Statement statement, String sql) throws SQLException {
        try (ResultSet result = statement.executeQuery(sql)) {
            return result.next() && result.getBoolean(1);
        }
    }

    private static String readScript(String resource) {
        try (InputStream stream = DemoDataSeeder.class.getResourceAsStream(resource)) {
            if (stream == null) {
                throw new IllegalStateException("Örnek veri dosyası bulunamadı: " + resource);
            }
            return new String(stream.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException("Örnek veri dosyası okunamadı", e);
        }
    }
}
