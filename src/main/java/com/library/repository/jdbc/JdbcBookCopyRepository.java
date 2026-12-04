package com.library.repository.jdbc;

import com.library.config.ConnectionPool;
import com.library.domain.enums.CopyStatus;
import com.library.domain.exception.NotFoundException;
import com.library.domain.model.BookCopy;
import com.library.repository.BookCopyRepository;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * {@link BookCopyRepository}'nin JDBC uygulaması ({@code book_copies} tablosu).
 *
 * <p>Durum sütunu yerel PostgreSQL enum tipidir ({@code copy_status_enum}); bu yüzden yazarken
 * {@code ?::copy_status_enum} dönüşümü kullanılır. Okurken {@code getString} yeterlidir.</p>
 */
public final class JdbcBookCopyRepository extends AbstractJdbcRepository<BookCopy>
        implements BookCopyRepository {

    private static final String LABEL = "Nüsha";

    /**
     * @param pool bağlantı havuzu
     */
    public JdbcBookCopyRepository(ConnectionPool pool) {
        super(pool, "book_copies", LABEL, JdbcBookCopyRepository::mapRow);
    }

    @Override
    public Optional<BookCopy> findByBarcode(String barcode) {
        Objects.requireNonNull(barcode, "barcode");
        return findOne("SELECT * FROM book_copies WHERE barcode = ?", ps -> ps.setString(1, barcode));
    }

    @Override
    public boolean existsByBarcode(String barcode) {
        Objects.requireNonNull(barcode, "barcode");
        return exists("SELECT EXISTS (SELECT 1 FROM book_copies WHERE barcode = ?)",
                ps -> ps.setString(1, barcode));
    }

    @Override
    public List<BookCopy> findByBookId(Long bookId) {
        Objects.requireNonNull(bookId, "bookId");
        return findMany("SELECT * FROM book_copies WHERE book_id = ? ORDER BY id", ps -> ps.setLong(1, bookId));
    }

    @Override
    public List<BookCopy> findByBookIdAndStatus(Long bookId, CopyStatus status) {
        Objects.requireNonNull(bookId, "bookId");
        Objects.requireNonNull(status, "status");
        return findMany("SELECT * FROM book_copies WHERE book_id = ? AND status = ?::copy_status_enum ORDER BY id",
                ps -> {
                    ps.setLong(1, bookId);
                    ps.setString(2, status.name());
                });
    }

    @Override
    public long countByBookIdAndStatus(Long bookId, CopyStatus status) {
        Objects.requireNonNull(bookId, "bookId");
        Objects.requireNonNull(status, "status");
        return execute(LABEL + " sayısı okunamadı.", connection -> {
            try (PreparedStatement ps = connection.prepareStatement(
                    "SELECT count(*) FROM book_copies WHERE book_id = ? AND status = ?::copy_status_enum")) {
                ps.setLong(1, bookId);
                ps.setString(2, status.name());
                try (ResultSet rs = ps.executeQuery()) {
                    rs.next();
                    return rs.getLong(1);
                }
            }
        });
    }

    @Override
    public long countByStatus(CopyStatus status) {
        Objects.requireNonNull(status, "status");
        return execute(LABEL + " sayısı okunamadı.", connection -> {
            try (PreparedStatement ps = connection.prepareStatement(
                    "SELECT count(*) FROM book_copies WHERE status = ?::copy_status_enum")) {
                ps.setString(1, status.name());
                try (ResultSet rs = ps.executeQuery()) {
                    rs.next();
                    return rs.getLong(1);
                }
            }
        });
    }

    @Override
    public Optional<BookCopy> findByIdForUpdate(Long id) {
        Objects.requireNonNull(id, "id");
        return findOne("SELECT * FROM book_copies WHERE id = ? FOR UPDATE", ps -> ps.setLong(1, id));
    }

    @Override
    protected BookCopy insert(Connection connection, BookCopy copy) throws SQLException {
        String sql = "INSERT INTO book_copies (book_id, barcode, shelf_location, status) "
                + "VALUES (?, ?, ?, ?::copy_status_enum) RETURNING id, created_at, updated_at";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            bind(ps, copy);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                mapBaseColumns(copy, rs);
                return copy;
            }
        }
    }

    @Override
    protected BookCopy update(Connection connection, BookCopy copy) throws SQLException {
        String sql = "UPDATE book_copies SET book_id = ?, barcode = ?, shelf_location = ?, "
                + "status = ?::copy_status_enum WHERE id = ? RETURNING updated_at";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            bind(ps, copy);
            ps.setLong(5, copy.getId());
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    throw new NotFoundException(LABEL, copy.getId());
                }
                copy.setUpdatedAt(rs.getObject("updated_at", LocalDateTime.class));
                return copy;
            }
        }
    }

    private static void bind(PreparedStatement ps, BookCopy copy) throws SQLException {
        ps.setLong(1, copy.getBookId());
        ps.setString(2, copy.getBarcode());
        ps.setString(3, copy.getShelfLocation());
        ps.setString(4, copy.getStatus().name());
    }

    static BookCopy mapRow(ResultSet rs) throws SQLException {
        BookCopy copy = new BookCopy();
        mapBaseColumns(copy, rs);
        copy.setBookId(rs.getLong("book_id"));
        copy.setBarcode(rs.getString("barcode"));
        copy.setShelfLocation(rs.getString("shelf_location"));
        copy.setStatus(CopyStatus.valueOf(rs.getString("status")));
        return copy;
    }
}
