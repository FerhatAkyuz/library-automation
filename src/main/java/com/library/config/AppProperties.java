package com.library.config;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Properties;

/**
 * Uygulama ayarlarını birden çok kaynaktan, sabit bir öncelik sırasıyla okur.
 *
 * <p><b>Öncelik (yüksekten düşüğe):</b></p>
 * <ol>
 *   <li><b>Ortam değişkeni:</b> {@code db.url} anahtarı için {@code LIBRARY_DB_URL}</li>
 *   <li><b>Sistem özelliği:</b> {@code -Ddb.url=...}</li>
 *   <li><b>{@code .env} dosyası</b> (çalışma klasöründe, yalnızca {@code LIBRARY_} önekli satırlar)</li>
 *   <li><b>{@code application.properties}</b> (classpath, varsayılan değerler)</li>
 * </ol>
 *
 * <p><b>Anahtar dönüşümü:</b> noktalar ve tireler alt çizgi olur, harfler büyür, {@code LIBRARY_}
 * öneki eklenir. Örnek: {@code db.pool.maximum-size} -> {@code LIBRARY_DB_POOL_MAXIMUM_SIZE}.</p>
 *
 * <p><b>{@code .env} biçimi:</b> her satır {@code ANAHTAR=değer}; {@code #} ile başlayan satırlar
 * yorumdur. Değerin sonuna satır içi yorum <b>yazılmaz</b> (şifrelerde {@code #} geçebilir).
 * Değer tırnak içinde yazılabilir; tırnaklar atılır.</p>
 *
 * <p>Kaynaklar yapıcıdan verildiği için sınıf, gerçek ortama dokunmadan test edilebilir.
 * Gerçek kaynaklarla kurmak için {@link #load()} kullanılır. Yapılandırma hataları
 * ({@link IllegalStateException}) uygulamanın başlangıcında fırlatılır; kullanıcının
 * düzeltebileceği bir girdi hatası değil, kurulum hatasıdır. Bu sınıf değerleri asla loglamaz
 * ve {@code toString()} sağlamaz; böylece şifreler yanlışlıkla yazdırılamaz.</p>
 */
public final class AppProperties {

    /** Ortam değişkeni ve {@code .env} anahtarlarının öneki. */
    static final String ENV_PREFIX = "LIBRARY_";

    private static final String CLASSPATH_RESOURCE = "/application.properties";
    private static final Path DOT_ENV_FILE = Path.of(".env");

    private final Properties fileProperties;
    private final Map<String, String> environment;
    private final Properties systemProperties;
    private final Map<String, String> dotEnv;

    /**
     * Verilen kaynaklarla bir ayar okuyucu oluşturur.
     *
     * @param fileProperties   {@code application.properties} içeriği
     * @param environment      ortam değişkenleri (Windows'ta büyük/küçük harf duyarsız harita
     *                         olduğu için kopyalanmaz, salt okunur sarılır)
     * @param systemProperties sistem özellikleri ({@code -D...})
     * @param dotEnv           {@code .env} içeriği (anahtarlar {@code LIBRARY_...} biçiminde)
     */
    public AppProperties(Properties fileProperties,
                         Map<String, String> environment,
                         Properties systemProperties,
                         Map<String, String> dotEnv) {
        this.fileProperties = copyOf(Objects.requireNonNull(fileProperties, "fileProperties"));
        this.environment = Collections.unmodifiableMap(Objects.requireNonNull(environment, "environment"));
        this.systemProperties = copyOf(Objects.requireNonNull(systemProperties, "systemProperties"));
        this.dotEnv = Map.copyOf(Objects.requireNonNull(dotEnv, "dotEnv"));
    }

    /**
     * Gerçek kaynaklardan (classpath, ortam, sistem özellikleri, {@code .env}) okuyucu kurar.
     *
     * @return hazır ayar okuyucu
     * @throws IllegalStateException {@code application.properties} bulunamazsa veya
     *                               {@code .env} okunamazsa
     */
    public static AppProperties load() {
        return new AppProperties(
                loadClasspathProperties(),
                System.getenv(),
                System.getProperties(),
                loadDotEnv(DOT_ENV_FILE));
    }

    /**
     * Anahtarın değerini öncelik sırasına göre arar. Boş değerler "tanımsız" sayılır.
     *
     * @param key ayar anahtarı (ör. {@code db.url})
     * @return bulunan (kırpılmış) değer
     */
    public Optional<String> find(String key) {
        Objects.requireNonNull(key, "key");
        String envKey = toEnvKey(key);
        return firstPresent(
                environment.get(envKey),
                systemProperties.getProperty(key),
                dotEnv.get(envKey),
                fileProperties.getProperty(key));
    }

    /**
     * Zorunlu bir ayarı okur.
     *
     * @param key ayar anahtarı
     * @return değer
     * @throws IllegalStateException ayar hiçbir kaynakta tanımlı değilse
     */
    public String getRequired(String key) {
        return find(key).orElseThrow(() -> new IllegalStateException(
                "Yapılandırma değeri eksik: '" + key + "'. application.properties içinde veya "
                        + toEnvKey(key) + " ortam değişkeni / .env girdisi olarak tanımlayın."));
    }

    /**
     * @param key          ayar anahtarı
     * @param defaultValue ayar yoksa dönecek değer
     * @return ayarın değeri veya varsayılan
     */
    public String getString(String key, String defaultValue) {
        return find(key).orElse(defaultValue);
    }

    /**
     * @param key          ayar anahtarı
     * @param defaultValue ayar yoksa dönecek değer
     * @return tam sayı değeri veya varsayılan
     * @throws IllegalStateException değer sayı değilse
     */
    public int getInt(String key, int defaultValue) {
        return find(key).map(value -> {
            try {
                return Integer.parseInt(value);
            } catch (NumberFormatException e) {
                throw notANumber(key, value, e);
            }
        }).orElse(defaultValue);
    }

    /**
     * @param key          ayar anahtarı
     * @param defaultValue ayar yoksa dönecek değer
     * @return uzun tam sayı değeri veya varsayılan
     * @throws IllegalStateException değer sayı değilse
     */
    public long getLong(String key, long defaultValue) {
        return find(key).map(value -> {
            try {
                return Long.parseLong(value);
            } catch (NumberFormatException e) {
                throw notANumber(key, value, e);
            }
        }).orElse(defaultValue);
    }

    /**
     * @param key          ayar anahtarı
     * @param defaultValue ayar yoksa dönecek değer
     * @return mantıksal değer veya varsayılan (yalnızca {@code true} / {@code false} kabul edilir)
     * @throws IllegalStateException değer true/false değilse
     */
    public boolean getBoolean(String key, boolean defaultValue) {
        return find(key).map(value -> {
            if (value.equalsIgnoreCase("true")) {
                return true;
            }
            if (value.equalsIgnoreCase("false")) {
                return false;
            }
            throw new IllegalStateException(
                    "'" + key + "' ayarı true veya false olmalıdır, bulunan: " + value);
        }).orElse(defaultValue);
    }

    /**
     * Ayar anahtarını ortam değişkeni adına çevirir.
     *
     * @param key ayar anahtarı (ör. {@code db.pool.maximum-size})
     * @return ortam değişkeni adı (ör. {@code LIBRARY_DB_POOL_MAXIMUM_SIZE})
     */
    static String toEnvKey(String key) {
        return ENV_PREFIX + key.toUpperCase(Locale.ROOT).replace('.', '_').replace('-', '_');
    }

    /**
     * {@code .env} satırlarını ayrıştırır. Boş satırlar, yorumlar, {@code =} içermeyen satırlar ve
     * {@code LIBRARY_} ile başlamayan anahtarlar (ör. {@code POSTGRES_*}) yok sayılır.
     * Windows Not Defteri'nin eklediği UTF-8 BOM işareti temizlenir.
     *
     * @param lines dosya satırları
     * @return anahtar-değer haritası
     */
    static Map<String, String> parseDotEnv(List<String> lines) {
        Map<String, String> result = new HashMap<>();
        for (int i = 0; i < lines.size(); i++) {
            String line = lines.get(i);
            if (i == 0 && line.startsWith("\uFEFF")) {
                line = line.substring(1);
            }
            line = line.strip();
            if (line.isEmpty() || line.startsWith("#")) {
                continue;
            }
            int separator = line.indexOf('=');
            if (separator <= 0) {
                continue;
            }
            String key = line.substring(0, separator).strip();
            if (!key.startsWith(ENV_PREFIX)) {
                continue;
            }
            result.put(key, unquote(line.substring(separator + 1).strip()));
        }
        return Map.copyOf(result);
    }

    /**
     * {@code .env} dosyasını okur; dosya yoksa boş harita döner.
     *
     * @param path dosya yolu
     * @return anahtar-değer haritası
     * @throws IllegalStateException dosya var ama okunamıyorsa (ör. UTF-8 olmayan kodlama)
     */
    static Map<String, String> loadDotEnv(Path path) {
        if (!Files.isRegularFile(path)) {
            return Map.of();
        }
        try {
            return parseDotEnv(Files.readAllLines(path, StandardCharsets.UTF_8));
        } catch (IOException e) {
            throw new IllegalStateException(
                    ".env dosyası okunamadı (UTF-8 olarak kaydedildiğinden emin olun): "
                            + path.toAbsolutePath(), e);
        }
    }

    private static Properties loadClasspathProperties() {
        try (InputStream in = AppProperties.class.getResourceAsStream(CLASSPATH_RESOURCE)) {
            if (in == null) {
                throw new IllegalStateException("application.properties classpath içinde bulunamadı.");
            }
            Properties properties = new Properties();
            try (Reader reader = new InputStreamReader(in, StandardCharsets.UTF_8)) {
                properties.load(reader);
            }
            return properties;
        } catch (IOException e) {
            throw new IllegalStateException("application.properties okunamadı.", e);
        }
    }

    private static Optional<String> firstPresent(String... candidates) {
        for (String candidate : candidates) {
            if (candidate != null && !candidate.isBlank()) {
                return Optional.of(candidate.strip());
            }
        }
        return Optional.empty();
    }

    private static String unquote(String value) {
        if (value.length() >= 2) {
            char first = value.charAt(0);
            char last = value.charAt(value.length() - 1);
            if ((first == '"' && last == '"') || (first == '\'' && last == '\'')) {
                return value.substring(1, value.length() - 1);
            }
        }
        return value;
    }

    private static Properties copyOf(Properties source) {
        Properties copy = new Properties();
        copy.putAll(source);
        return copy;
    }

    private static IllegalStateException notANumber(String key, String value, NumberFormatException cause) {
        return new IllegalStateException("'" + key + "' ayarı sayı olmalıdır, bulunan: " + value, cause);
    }
}
