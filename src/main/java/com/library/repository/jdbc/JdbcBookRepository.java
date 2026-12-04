package com.library.repository.jdbc;

import com.library.config.ConnectionPool;
import com.library.domain.exception.NotFoundException;
import com.library.domain.exception.ValidationException;
import com.library.domain.model.Author;
import com.library.domain.model.Book;
import com.library.domain.model.Category;
import com.library.domain.model.Publisher;
import com.library.repository.BookRepository;
import com.library.repository.TransactionManager;

import java.sql.Array;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.BiConsumer;

/**
 * {@link BookRepository}'nin JDBC uygulaması ({@code books}, {@code book_authors},
 * {@code book_categories} tabloları).
 *
 * <p><b>Okuma:</b> Önce kitap satırları okunur; ardından <b>tüm kitaplar için tek seferde</b>
 * yayınevleri, yazarlar ve kategoriler yüklenir ({@code = ANY(?)} ile toplu sorgu). Böylece N kitap
 * için N+1 sorgu değil, sabit 4 sorgu çalışır ("N+1 problemi" önlenir). Dört sorgu tek bağlantıda
 * çalışır.</p>
 *
 * <p><b>Yazma:</b> {@link #save(Book)} bir {@link TransactionManager} transaction'ı içinde çalışır:
 * kitap satırı yazılır, ardından ilişki tabloları kitabın listelerine eşitlenir (eski bağlantılar
 * silinir, güncel olanlar eklenir). Biri hata verirse hepsi geri alınır.</p>
 *
 * <p>Temel sınıfın {@code rowMapper}'ı yalnızca {@code books} sütunlarını eşler; ilişkiler ayrıca
 * yüklenir. Bu yüzden {@code findById} ve {@code findAll} bu sınıfta bilinçli olarak yeniden
 * yazılmıştır.</p>
 */
public final class JdbcBookRepository extends AbstractJdbcRepository<Book> implements BookRepository {

    private static final String LABEL = "Kitap";

    private static final String AUTHORS_SQL =
            "SELECT ba.book_id, a.* FROM book_authors ba JOIN authors a ON a.id = ba.author_id "
                    + "WHERE ba.book_id = ANY (?) ORDER BY ba.book_id, a.full_name, a.id";
    private static final String CATEGORIES_SQL =
            "SELECT bc.book_id, c.* FROM book_categories bc JOIN categories c ON c.id = bc.category_id "
                    + "WHERE bc.book_id = ANY (?) ORDER BY bc.book_id, c.name, c.id";

    private final TransactionManager transactionManager;

    /**
     * @param pool               bağlantı havuzu
     * @param transactionManager kitap ve ilişkilerini atomik yazmak için kullanılır
     */
    public JdbcBookRepository(ConnectionPool pool, TransactionManager transactionManager) {
        super(pool, "books", LABEL, JdbcBookRepository::mapBookColumns);
        this.transactionManager = Objects.requireNonNull(transactionManager, "transactionManager");
    }

    // ------------------------------------------------------------------
    // Okuma
    // ------------------------------------------------------------------

    @Override
    public Optional<Book> findById(Long id) {
        Objects.requireNonNull(id, "id");
        return loadBooks("SELECT * FROM books WHERE id = ?", ps -> ps.setLong(1, id)).stream().findFirst();
    }

    @Override
    public List<Book> findAll() {
        return loadBooks("SELECT * FROM books ORDER BY id", ps -> { });
    }

    @Override
    public Optional<Book> findByIsbn(String isbn) {
        Objects.requireNonNull(isbn, "isbn");
        String normalized = Book.normalizeIsbn(isbn);
        if (normalized == null) {
            return Optional.empty();
        }
        return loadBooks("SELECT * FROM books WHERE isbn = ?", ps -> ps.setString(1, normalized))
                .stream().findFirst();
    }

    @Override
    public boolean existsByIsbn(String isbn) {
        Objects.requireNonNull(isbn, "isbn");
        String normalized = Book.normalizeIsbn(isbn);
        if (normalized == null) {
            return false;
        }
        return exists("SELECT EXISTS (SELECT 1 FROM books WHERE isbn = ?)", ps -> ps.setString(1, normalized));
    }

    @Override
    public List<Book> searchByTitle(String fragment) {
        Objects.requireNonNull(fragment, "fragment");
        String pattern = "%" + escapeLike(fragment) + "%";
        return loadBooks("SELECT * FROM books WHERE title ILIKE ? ESCAPE '\\' ORDER BY title, id",
                ps -> ps.setString(1, pattern));
    }

    @Override
    public List<Book> findByAuthorId(Long authorId) {
        Objects.requireNonNull(authorId, "authorId");
        return loadBooks("SELECT b.* FROM books b WHERE EXISTS "
                        + "(SELECT 1 FROM book_authors ba WHERE ba.book_id = b.id AND ba.author_id = ?) "
                        + "ORDER BY b.title, b.id",
                ps -> ps.setLong(1, authorId));
    }

    @Override
    public List<Book> findByCategoryId(Long categoryId) {
        Objects.requireNonNull(categoryId, "categoryId");
        return loadBooks("SELECT b.* FROM books b WHERE EXISTS "
                        + "(SELECT 1 FROM book_categories bc WHERE bc.book_id = b.id AND bc.category_id = ?) "
                        + "ORDER BY b.title, b.id",
                ps -> ps.setLong(1, categoryId));
    }

    @Override
    public List<Book> findByPublisherId(Long publisherId) {
        Objects.requireNonNull(publisherId, "publisherId");
        return loadBooks("SELECT * FROM books WHERE publisher_id = ? ORDER BY title, id",
                ps -> ps.setLong(1, publisherId));
    }

    // ------------------------------------------------------------------
    // Yazma
    // ------------------------------------------------------------------

    /**
     * Kitabı ve ilişkilerini tek transaction'da kaydeder.
     *
     * @throws ValidationException yayınevi, yazar veya kategori henüz kaydedilmemişse
     */
    @Override
    public Book save(Book book) {
        Objects.requireNonNull(book, "book");
        requirePersistedReferences(book);
        return transactionManager.inTransaction(() -> super.save(book));
    }

    @Override
    protected Book insert(Connection connection, Book book) throws SQLException {
        String sql = "INSERT INTO books (isbn, title, publisher_id, publish_year, language, page_count, "
                + "description) VALUES (?, ?, ?, ?, ?, ?, ?) RETURNING id, created_at, updated_at";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            bindBookColumns(ps, book);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                mapBaseColumns(book, rs);
            }
        }
        replaceRelations(connection, book);
        return book;
    }

    @Override
    protected Book update(Connection connection, Book book) throws SQLException {
        String sql = "UPDATE books SET isbn = ?, title = ?, publisher_id = ?, publish_year = ?, "
                + "language = ?, page_count = ?, description = ? WHERE id = ? RETURNING updated_at";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            bindBookColumns(ps, book);
            ps.setLong(8, book.getId());
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    throw new NotFoundException(LABEL, book.getId());
                }
                book.setUpdatedAt(rs.getObject("updated_at", LocalDateTime.class));
            }
        }
        replaceRelations(connection, book);
        return book;
    }

    // ------------------------------------------------------------------
    // Yardımcılar: yazma
    // ------------------------------------------------------------------

    private static void requirePersistedReferences(Book book) {
        Publisher publisher = book.getPublisher();
        if (publisher != null && publisher.isNew()) {
            throw new ValidationException("Yayınevi",
                    "Yayınevi önce kaydedilmelidir: " + publisher.getName());
        }
        for (Author author : book.getAuthors()) {
            if (author.isNew()) {
                throw new ValidationException("Yazar", "Yazar önce kaydedilmelidir: " + author.getFullName());
            }
        }
        for (Category category : book.getCategories()) {
            if (category.isNew()) {
                throw new ValidationException("Kategori",
                        "Kategori önce kaydedilmelidir: " + category.getName());
            }
        }
    }

    private static void bindBookColumns(PreparedStatement ps, Book book) throws SQLException {
        ps.setString(1, book.getIsbn());
        ps.setString(2, book.getTitle());
        setNullableLong(ps, 3, book.getPublisher() == null ? null : book.getPublisher().getId());
        setNullableInt(ps, 4, book.getPublishYear());
        ps.setString(5, book.getLanguage());
        setNullableInt(ps, 6, book.getPageCount());
        ps.setString(7, book.getDescription());
    }

    private static void setNullableLong(PreparedStatement ps, int index, Long value) throws SQLException {
        if (value == null) {
            ps.setNull(index, Types.BIGINT);
        } else {
            ps.setLong(index, value);
        }
    }

    private static void setNullableInt(PreparedStatement ps, int index, Integer value) throws SQLException {
        if (value == null) {
            ps.setNull(index, Types.INTEGER);
        } else {
            ps.setInt(index, value);
        }
    }

    private static void replaceRelations(Connection connection, Book book) throws SQLException {
        replaceLinks(connection, "book_authors", "author_id", book.getId(),
                book.getAuthors().stream().map(Author::getId).toList());
        replaceLinks(connection, "book_categories", "category_id", book.getId(),
                book.getCategories().stream().map(Category::getId).toList());
    }

    /** Bağlantı tablosunu verilen kimliklere eşitler: önce kitabın eski bağlantılarını siler, sonra ekler. */
    private static void replaceLinks(Connection connection, String table, String column,
                                     long bookId, List<Long> targetIds) throws SQLException {
        try (PreparedStatement delete = connection.prepareStatement(
                "DELETE FROM " + table + " WHERE book_id = ?")) {
            delete.setLong(1, bookId);
            delete.executeUpdate();
        }
        if (targetIds.isEmpty()) {
            return;
        }
        try (PreparedStatement insert = connection.prepareStatement(
                "INSERT INTO " + table + " (book_id, " + column + ") VALUES (?, ?)")) {
            for (Long targetId : targetIds) {
                insert.setLong(1, bookId);
                insert.setLong(2, targetId);
                insert.addBatch();
            }
            insert.executeBatch();
        }
    }

    // ------------------------------------------------------------------
    // Yardımcılar: okuma
    // ------------------------------------------------------------------

    /** Yalnızca {@code books} sütunlarını eşler; yayınevi ve ilişkiler ayrıca yüklenir. */
    private static Book mapBookColumns(ResultSet rs) throws SQLException {
        Book book = new Book();
        mapBaseColumns(book, rs);
        book.setIsbn(rs.getString("isbn"));
        book.setTitle(rs.getString("title"));
        book.setPublishYear(rs.getObject("publish_year", Integer.class));
        book.setLanguage(rs.getString("language"));
        book.setPageCount(rs.getObject("page_count", Integer.class));
        book.setDescription(rs.getString("description"));
        return book;
    }

    /** Kitapları okur, ardından yayınevi, yazar ve kategorileri toplu sorgularla yükler. */
    private List<Book> loadBooks(String sql, StatementBinder binder) {
        return execute(LABEL + " kayıtları okunamadı.", connection -> {
            List<Book> books = new ArrayList<>();
            Map<Long, Long> publisherIdByBookId = new HashMap<>();
            try (PreparedStatement ps = connection.prepareStatement(sql)) {
                binder.bind(ps);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        Book book = mapBookColumns(rs);
                        books.add(book);
                        Long publisherId = rs.getObject("publisher_id", Long.class);
                        if (publisherId != null) {
                            publisherIdByBookId.put(book.getId(), publisherId);
                        }
                    }
                }
            }
            if (!books.isEmpty()) {
                hydrate(connection, books, publisherIdByBookId);
            }
            return books;
        });
    }

    private static void hydrate(Connection connection, List<Book> books,
                                Map<Long, Long> publisherIdByBookId) throws SQLException {
        Map<Long, Book> byId = new HashMap<>();
        for (Book book : books) {
            byId.put(book.getId(), book);
        }
        Array bookIds = connection.createArrayOf("bigint", byId.keySet().toArray(Long[]::new));
        try {
            attachPublishers(connection, byId, publisherIdByBookId);
            attachLinked(connection, AUTHORS_SQL, bookIds, byId, JdbcAuthorRepository::mapRow, Book::setAuthors);
            attachLinked(connection, CATEGORIES_SQL, bookIds, byId,
                    JdbcCategoryRepository::mapRow, Book::setCategories);
        } finally {
            bookIds.free();
        }
    }

    private static void attachPublishers(Connection connection, Map<Long, Book> byId,
                                         Map<Long, Long> publisherIdByBookId) throws SQLException {
        if (publisherIdByBookId.isEmpty()) {
            return;
        }
        Long[] publisherIds = publisherIdByBookId.values().stream().distinct().toArray(Long[]::new);
        Array publisherIdArray = connection.createArrayOf("bigint", publisherIds);
        try (PreparedStatement ps = connection.prepareStatement("SELECT * FROM publishers WHERE id = ANY (?)")) {
            ps.setArray(1, publisherIdArray);
            Map<Long, Publisher> publishers = new HashMap<>();
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Publisher publisher = JdbcPublisherRepository.mapRow(rs);
                    publishers.put(publisher.getId(), publisher);
                }
            }
            publisherIdByBookId.forEach(
                    (bookId, publisherId) -> byId.get(bookId).setPublisher(publishers.get(publisherId)));
        } finally {
            publisherIdArray.free();
        }
    }

    /**
     * {@code book_id} sütunu ve bağlı varlığın sütunlarını döndüren bir sorguyu çalıştırıp sonucu
     * ilgili kitaplara dağıtır.
     */
    private static <X> void attachLinked(Connection connection, String sql, Array bookIds,
                                         Map<Long, Book> byId, RowMapper<X> mapper,
                                         BiConsumer<Book, List<X>> setter) throws SQLException {
        Map<Long, List<X>> linkedByBookId = new HashMap<>();
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setArray(1, bookIds);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    linkedByBookId.computeIfAbsent(rs.getLong("book_id"), key -> new ArrayList<>())
                            .add(mapper.map(rs));
                }
            }
        }
        linkedByBookId.forEach((bookId, linked) -> setter.accept(byId.get(bookId), linked));
    }
}
