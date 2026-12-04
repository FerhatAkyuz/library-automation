package com.library.repository.jdbc;

import com.library.config.ConnectionPool;
import com.library.domain.exception.AppException;
import com.library.domain.exception.BusinessRuleException;
import com.library.domain.exception.DataAccessException;
import com.library.domain.model.BaseEntity;
import com.library.repository.Repository;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Tüm JDBC repository'lerinin ortak iskeleti (Template Method deseni).
 *
 * <p>Her repository'de tekrarlanacak işleri bir kez burada çözer: bağlantıyı havuzdan alıp
 * kapatma, {@link SQLException}'ı uygulama istisnalarına çevirme, {@code findById},
 * {@code findAll}, {@code existsById}, {@code count}, {@code deleteById} ve
 * INSERT/UPDATE ayrımı. Alt sınıflar yalnızca varlığa özgü kısmı yazar:
 * satırı nesneye çeviren {@link RowMapper} ile {@link #insert} ve {@link #update} SQL'leri.</p>
 *
 * <p><b>Güvenlik:</b> Tüm sorgular {@link PreparedStatement} ile parametrelidir
 * (SQL injection koruması). Yalnızca {@code tableName} metne eklenir; bu değer alt sınıfın
 * sabitidir, kullanıcı girdisi değildir.</p>
 *
 * <p><b>Transaction desteği:</b> Bağlantı edinme tek noktada ({@link #execute}) toplanmıştır.
 * Çağıran thread'in açık bir transaction'ı varsa ({@code TransactionManager}) işler o transaction'ın
 * bağlantısında çalışır ve bağlantı kapatılmaz; yoksa her işlem kendi bağlantısını alır ve geri
 * verir. Alt sınıflar bu farkı bilmek zorunda değildir.</p>
 *
 * @param <T> yönetilen varlık türü
 */
public abstract class AbstractJdbcRepository<T extends BaseEntity> implements Repository<T, Long> {

    /** Bir sonuç satırını varlığa çevirir. */
    @FunctionalInterface
    public interface RowMapper<T> {
        /**
         * @param rs imleci geçerli satırda duran sonuç kümesi ({@code next()} çağrılmamalı)
         * @return satırdan üretilen nesne
         * @throws SQLException sütun okunamazsa
         */
        T map(ResultSet rs) throws SQLException;
    }

    /** {@link SQLException} fırlatabilen işlev. */
    @FunctionalInterface
    public interface SqlFunction<I, R> {
        /**
         * @param input işlevin girdisi
         * @return sonuç
         * @throws SQLException veritabanı hatasında
         */
        R apply(I input) throws SQLException;
    }

    /** Hazırlanmış sorgunun parametrelerini bağlar. */
    @FunctionalInterface
    public interface StatementBinder {
        /**
         * @param statement parametreleri bağlanacak sorgu
         * @throws SQLException parametre bağlanamazsa
         */
        void bind(PreparedStatement statement) throws SQLException;
    }

    private static final String SQLSTATE_UNIQUE_VIOLATION = "23505";
    private static final String SQLSTATE_FOREIGN_KEY_VIOLATION = "23503";

    private final ConnectionPool pool;
    private final String tableName;
    private final String entityLabel;
    private final RowMapper<T> rowMapper;

    /**
     * @param pool        bağlantı havuzu
     * @param tableName   varlığın tablosu (sabit bir değer olmalı, kullanıcı girdisi değil)
     * @param entityLabel hata mesajlarında görünecek Türkçe ad (ör. "Yayınevi")
     * @param rowMapper   satır-nesne dönüştürücü
     */
    protected AbstractJdbcRepository(ConnectionPool pool, String tableName,
                                     String entityLabel, RowMapper<T> rowMapper) {
        this.pool = Objects.requireNonNull(pool, "pool");
        this.tableName = Objects.requireNonNull(tableName, "tableName");
        this.entityLabel = Objects.requireNonNull(entityLabel, "entityLabel");
        this.rowMapper = Objects.requireNonNull(rowMapper, "rowMapper");
    }

    // ------------------------------------------------------------------
    // Repository sözleşmesi
    // ------------------------------------------------------------------

    @Override
    public Optional<T> findById(Long id) {
        Objects.requireNonNull(id, "id");
        return findOne("SELECT * FROM " + tableName + " WHERE id = ?", ps -> ps.setLong(1, id));
    }

    @Override
    public List<T> findAll() {
        return findMany("SELECT * FROM " + tableName + " ORDER BY id", ps -> { });
    }

    @Override
    public T save(T entity) {
        Objects.requireNonNull(entity, "entity");
        return execute(entityLabel + " kaydedilemedi.",
                connection -> entity.isNew() ? insert(connection, entity) : update(connection, entity));
    }

    @Override
    public boolean deleteById(Long id) {
        Objects.requireNonNull(id, "id");
        return execute(entityLabel + " silinemedi.", connection -> {
            try (PreparedStatement ps = connection.prepareStatement(
                    "DELETE FROM " + tableName + " WHERE id = ?")) {
                ps.setLong(1, id);
                return ps.executeUpdate() > 0;
            }
        });
    }

    @Override
    public boolean existsById(Long id) {
        Objects.requireNonNull(id, "id");
        return exists("SELECT EXISTS (SELECT 1 FROM " + tableName + " WHERE id = ?)",
                ps -> ps.setLong(1, id));
    }

    @Override
    public long count() {
        return execute(entityLabel + " sayısı okunamadı.", connection -> {
            try (PreparedStatement ps = connection.prepareStatement("SELECT count(*) FROM " + tableName);
                 ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getLong(1);
            }
        });
    }

    // ------------------------------------------------------------------
    // Alt sınıfların yazacağı kısım
    // ------------------------------------------------------------------

    /**
     * Yeni varlığı ekler ve veritabanının ürettiği değerleri (id, created_at, updated_at)
     * nesneye yazar. Genellikle {@code INSERT ... RETURNING id, created_at, updated_at} kullanılır.
     *
     * @param connection kullanılacak bağlantı (kapatılmamalı)
     * @param entity     eklenecek varlık
     * @return aynı varlık, üretilen değerlerle doldurulmuş
     * @throws SQLException veritabanı hatasında
     */
    protected abstract T insert(Connection connection, T entity) throws SQLException;

    /**
     * Var olan varlığı günceller ve {@code updated_at} değerini nesneye yazar. Kayıt yoksa
     * {@link com.library.domain.exception.NotFoundException} fırlatılmalıdır.
     *
     * @param connection kullanılacak bağlantı (kapatılmamalı)
     * @param entity     güncellenecek varlık
     * @return aynı varlık, güncel {@code updated_at} ile
     * @throws SQLException veritabanı hatasında
     */
    protected abstract T update(Connection connection, T entity) throws SQLException;

    // ------------------------------------------------------------------
    // Alt sınıflar için yardımcılar
    // ------------------------------------------------------------------

    /**
     * Havuzdan bağlantı alıp işi çalıştırır, bağlantıyı mutlaka geri verir ve
     * {@link SQLException}'ı uygulama istisnasına çevirir. Uygulama istisnaları
     * ({@link AppException}) olduğu gibi yukarı geçer.
     *
     * <p>Thread'in açık bir transaction'ı varsa iş o transaction'ın bağlantısında çalışır ve bağlantı
     * <b>kapatılmaz</b> (transaction'ı yöneten taraf kapatır).</p>
     *
     * @param failureMessage beklenmeyen hatada kullanılacak mesaj
     * @param work           çalıştırılacak iş
     * @param <R>            iş sonucunun türü
     * @return işin sonucu
     */
    protected final <R> R execute(String failureMessage, SqlFunction<Connection, R> work) {
        Optional<Connection> transactional = pool.currentTransactionConnection();
        if (transactional.isPresent()) {
            return applyWork(transactional.get(), failureMessage, work);
        }
        try (Connection connection = pool.getConnection()) {
            return applyWork(connection, failureMessage, work);
        } catch (SQLException e) {
            throw translate(failureMessage, e);
        }
    }

    private <R> R applyWork(Connection connection, String failureMessage, SqlFunction<Connection, R> work) {
        try {
            return work.apply(connection);
        } catch (SQLException e) {
            throw translate(failureMessage, e);
        }
    }

    /**
     * Tek satır döndüren sorguyu çalıştırır.
     *
     * @param sql    parametreli SELECT sorgusu
     * @param binder parametre bağlayıcı
     * @return ilk satırdan üretilen varlık veya boş {@link Optional}
     */
    protected final Optional<T> findOne(String sql, StatementBinder binder) {
        return execute(entityLabel + " kaydı okunamadı.", connection -> {
            try (PreparedStatement ps = connection.prepareStatement(sql)) {
                binder.bind(ps);
                try (ResultSet rs = ps.executeQuery()) {
                    return rs.next() ? Optional.of(rowMapper.map(rs)) : Optional.<T>empty();
                }
            }
        });
    }

    /**
     * Çok satır döndüren sorguyu çalıştırır.
     *
     * @param sql    parametreli SELECT sorgusu
     * @param binder parametre bağlayıcı
     * @return varlıkların listesi (boş olabilir)
     */
    protected final List<T> findMany(String sql, StatementBinder binder) {
        return execute(entityLabel + " kayıtları okunamadı.", connection -> {
            try (PreparedStatement ps = connection.prepareStatement(sql)) {
                binder.bind(ps);
                try (ResultSet rs = ps.executeQuery()) {
                    List<T> result = new ArrayList<>();
                    while (rs.next()) {
                        result.add(rowMapper.map(rs));
                    }
                    return result;
                }
            }
        });
    }

    /**
     * {@code SELECT EXISTS (...)} biçimindeki sorguyu çalıştırır.
     *
     * @param sql    tek mantıksal sütun döndüren sorgu
     * @param binder parametre bağlayıcı
     * @return sorgu {@code true} döndürdüyse {@code true}
     */
    protected final boolean exists(String sql, StatementBinder binder) {
        return execute(entityLabel + " kontrolü yapılamadı.", connection -> {
            try (PreparedStatement ps = connection.prepareStatement(sql)) {
                binder.bind(ps);
                try (ResultSet rs = ps.executeQuery()) {
                    return rs.next() && rs.getBoolean(1);
                }
            }
        });
    }

    /**
     * Tüm varlıklarda ortak olan {@code id}, {@code created_at} ve {@code updated_at}
     * sütunlarını nesneye yazar. Sonuç kümesinde bu üç sütun bulunmalıdır
     * ({@code SELECT *} veya {@code RETURNING id, created_at, updated_at}).
     *
     * @param entity yazılacak varlık
     * @param rs     imleci geçerli satırda duran sonuç kümesi
     * @throws SQLException sütun okunamazsa
     */
    protected static void mapBaseColumns(BaseEntity entity, ResultSet rs) throws SQLException {
        entity.setId(rs.getLong("id"));
        entity.setCreatedAt(rs.getObject("created_at", LocalDateTime.class));
        entity.setUpdatedAt(rs.getObject("updated_at", LocalDateTime.class));
    }

    /**
     * {@link SQLException}'ı anlamlı bir uygulama istisnasına çevirir.
     *
     * <ul>
     *   <li>SQLSTATE 23505 (benzersizlik ihlali) -> {@link BusinessRuleException}</li>
     *   <li>SQLSTATE 23503 (ilişki/foreign key ihlali) -> {@link BusinessRuleException}</li>
     *   <li>diğerleri -> {@link DataAccessException}</li>
     * </ul>
     *
     * @param failureMessage genel hata mesajı
     * @param e              asıl istisna (neden olarak korunur)
     * @return fırlatılacak uygulama istisnası
     */
    protected AppException translate(String failureMessage, SQLException e) {
        String state = e.getSQLState();
        if (SQLSTATE_UNIQUE_VIOLATION.equals(state)) {
            return withCause(new BusinessRuleException(
                    entityLabel + " zaten kayıtlı: benzersiz olması gereken bir değer tekrar ediyor."), e);
        }
        if (SQLSTATE_FOREIGN_KEY_VIOLATION.equals(state)) {
            return withCause(new BusinessRuleException(
                    "İşlem yapılamadı: kayıt başka kayıtlarla ilişkili (referans bütünlüğü kuralı)."), e);
        }
        return new DataAccessException(failureMessage, e);
    }

    /**
     * Kullanıcı girdisini {@code LIKE}/{@code ILIKE} kalıbında düz metin olarak aranabilir hale
     * getirir: {@code \}, {@code %} ve {@code _} karakterlerinin önüne {@code \} koyar. Böylece
     * kullanıcının yazdığı "%" her şeyle eşleşmez, yalnızca "%" karakterini arar. Sorguda
     * {@code ESCAPE '\'} ile birlikte kullanılmalıdır.
     *
     * @param text kullanıcının yazdığı arama metni
     * @return kaçırılmış metin (baş ve sonuna joker eklemek çağıranın işidir)
     */
    protected static String escapeLike(String text) {
        return text.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
    }

    private static <E extends AppException> E withCause(E exception, SQLException cause) {
        exception.initCause(cause);
        return exception;
    }
}
