package com.library.repository.jdbc;

import com.library.config.ConnectionPool;
import com.library.domain.exception.NotFoundException;
import com.library.domain.model.Author;
import com.library.repository.AuthorRepository;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

/**
 * {@link AuthorRepository}'nin JDBC uygulaması ({@code authors} tablosu).
 *
 * <p>Ortak işleri {@link AbstractJdbcRepository} yapar. Bu sınıf yazara özgü kısmı bilir:
 * satırın nesneye çevrilmesi, INSERT/UPDATE ({@code biography} boş olabilir, {@code NULL} yazılır)
 * ve ada göre aramalar.</p>
 */
public final class JdbcAuthorRepository extends AbstractJdbcRepository<Author>
        implements AuthorRepository {

    private static final String LABEL = "Yazar";

    /**
     * @param pool bağlantı havuzu
     */
    public JdbcAuthorRepository(ConnectionPool pool) {
        super(pool, "authors", LABEL, JdbcAuthorRepository::mapRow);
    }

    @Override
    public List<Author> findByFullName(String fullName) {
        Objects.requireNonNull(fullName, "fullName");
        return findMany("SELECT * FROM authors WHERE full_name = ? ORDER BY id",
                ps -> ps.setString(1, fullName));
    }

    @Override
    public List<Author> searchByFullName(String fragment) {
        Objects.requireNonNull(fragment, "fragment");
        String pattern = "%" + escapeLike(fragment) + "%";
        return findMany("SELECT * FROM authors WHERE full_name ILIKE ? ESCAPE '\\' ORDER BY full_name, id",
                ps -> ps.setString(1, pattern));
    }

    @Override
    protected Author insert(Connection connection, Author author) throws SQLException {
        String sql = "INSERT INTO authors (full_name, biography) VALUES (?, ?) "
                + "RETURNING id, created_at, updated_at";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, author.getFullName());
            ps.setString(2, author.getBiography());
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                mapBaseColumns(author, rs);
                return author;
            }
        }
    }

    @Override
    protected Author update(Connection connection, Author author) throws SQLException {
        String sql = "UPDATE authors SET full_name = ?, biography = ? WHERE id = ? RETURNING updated_at";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, author.getFullName());
            ps.setString(2, author.getBiography());
            ps.setLong(3, author.getId());
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    throw new NotFoundException(LABEL, author.getId());
                }
                author.setUpdatedAt(rs.getObject("updated_at", LocalDateTime.class));
                return author;
            }
        }
    }

    private static Author mapRow(ResultSet rs) throws SQLException {
        Author author = new Author();
        mapBaseColumns(author, rs);
        author.setFullName(rs.getString("full_name"));
        author.setBiography(rs.getString("biography"));
        return author;
    }
}
