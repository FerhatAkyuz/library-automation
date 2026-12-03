package com.library.config;

/**
 * Veritabanı bağlantısı ve bağlantı havuzu için doğrulanmış, değiştirilemez ayar kümesi.
 *
 * <p>Java {@code record} olarak yazılmıştır: tüm alanlar {@code final}, constructor, erişimci
 * metotlar ({@code url()}, {@code username()} ...), {@code equals} ve {@code hashCode} derleyici
 * tarafından üretilir. Bu sınıfın tek işi veri taşımaktır; ayarları <i>okumak</i>
 * {@link AppProperties}'in, havuzu <i>kurmak</i> {@link ConnectionPool}'un sorumluluğudur
 * (Tek Sorumluluk).</p>
 *
 * <p><b>Fail-fast:</b> Geçersiz bir ayar (ör. boş şifre, {@code minimumIdle > maximumPoolSize})
 * uygulama başlarken, anlaşılır bir mesajla {@link IllegalStateException} üretir; sorun ilk
 * sorguda değil, hemen görülür.</p>
 *
 * <p><b>Güvenlik:</b> {@link #toString()} şifreyi maskeler; yanlışlıkla loga yazılsa bile sızmaz.</p>
 *
 * @param url                       JDBC adresi ({@code jdbc:postgresql://...})
 * @param username                  veritabanı kullanıcısı
 * @param password                  veritabanı şifresi
 * @param poolName                  havuz adı (loglarda görünür)
 * @param maximumPoolSize           havuzdaki en fazla bağlantı sayısı (en az 1)
 * @param minimumIdle               boşta bekletilecek en az bağlantı (0..maximumPoolSize)
 * @param connectionTimeoutMs       havuzdan bağlantı beklemenin zaman aşımı (en az 250 ms)
 * @param idleTimeoutMs             boş bağlantının kapatılma süresi (0 = kapalı, aksi halde en az 10 sn)
 * @param maxLifetimeMs             bağlantının en uzun ömrü (0 = sınırsız, aksi halde en az 30 sn)
 * @param leakDetectionThresholdMs  sızıntı tespiti eşiği (0 = kapalı, aksi halde en az 2 sn)
 */
public record DatabaseConfig(
        String url,
        String username,
        String password,
        String poolName,
        int maximumPoolSize,
        int minimumIdle,
        long connectionTimeoutMs,
        long idleTimeoutMs,
        long maxLifetimeMs,
        long leakDetectionThresholdMs) {

    private static final String POSTGRES_URL_PREFIX = "jdbc:postgresql:";

    /**
     * Kompakt constructor: değerleri doğrular ve metinleri kırpar.
     *
     * @throws IllegalStateException herhangi bir ayar geçersizse
     */
    public DatabaseConfig {
        url = requireText(url, "db.url");
        if (!url.startsWith(POSTGRES_URL_PREFIX)) {
            throw new IllegalStateException(
                    "db.url '" + POSTGRES_URL_PREFIX + "' ile başlamalıdır, bulunan: " + url);
        }
        username = requireText(username, "db.username");
        password = requireText(password, "db.password");
        poolName = requireText(poolName, "db.pool.name");

        require(maximumPoolSize >= 1,
                "db.pool.maximum-size en az 1 olmalıdır: " + maximumPoolSize);
        require(minimumIdle >= 0 && minimumIdle <= maximumPoolSize,
                "db.pool.minimum-idle 0 ile maximum-size (" + maximumPoolSize + ") arasında olmalıdır: "
                        + minimumIdle);
        require(connectionTimeoutMs >= 250,
                "db.pool.connection-timeout-ms en az 250 olmalıdır: " + connectionTimeoutMs);
        require(idleTimeoutMs == 0 || idleTimeoutMs >= 10_000,
                "db.pool.idle-timeout-ms 0 veya en az 10000 olmalıdır: " + idleTimeoutMs);
        require(maxLifetimeMs == 0 || maxLifetimeMs >= 30_000,
                "db.pool.max-lifetime-ms 0 veya en az 30000 olmalıdır: " + maxLifetimeMs);
        require(leakDetectionThresholdMs == 0 || leakDetectionThresholdMs >= 2_000,
                "db.pool.leak-detection-threshold-ms 0 veya en az 2000 olmalıdır: "
                        + leakDetectionThresholdMs);
    }

    /**
     * Ayarları {@link AppProperties} üzerinden okuyarak yapılandırma nesnesi üretir.
     * Anahtarlar {@code application.properties} içindeki adlarla aynıdır.
     *
     * @param properties ayar okuyucu
     * @return doğrulanmış yapılandırma
     * @throws IllegalStateException zorunlu ayar eksikse veya değer geçersizse
     */
    public static DatabaseConfig from(AppProperties properties) {
        return new DatabaseConfig(
                properties.getRequired("db.url"),
                properties.getRequired("db.username"),
                properties.getRequired("db.password"),
                properties.getString("db.pool.name", "LibraryPool"),
                properties.getInt("db.pool.maximum-size", 10),
                properties.getInt("db.pool.minimum-idle", 2),
                properties.getLong("db.pool.connection-timeout-ms", 30_000L),
                properties.getLong("db.pool.idle-timeout-ms", 600_000L),
                properties.getLong("db.pool.max-lifetime-ms", 1_800_000L),
                properties.getLong("db.pool.leak-detection-threshold-ms", 0L));
    }

    /**
     * Şifreyi maskeleyerek okunabilir bir özet verir.
     */
    @Override
    public String toString() {
        return "DatabaseConfig[url=" + url
                + ", username=" + username
                + ", password=****"
                + ", poolName=" + poolName
                + ", maximumPoolSize=" + maximumPoolSize
                + ", minimumIdle=" + minimumIdle + ']';
    }

    private static String requireText(String value, String name) {
        if (value == null || value.isBlank()) {
            throw new IllegalStateException(name + " boş olamaz.");
        }
        return value.strip();
    }

    private static void require(boolean condition, String message) {
        if (!condition) {
            throw new IllegalStateException(message);
        }
    }
}
