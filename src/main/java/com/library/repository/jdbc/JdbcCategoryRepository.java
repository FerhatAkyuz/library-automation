package com.library.repository.jdbc;

import com.library.config.ConnectionPool;
import com.library.domain.exception.NotFoundException;
import com.library.domain.model.Category;
import com.library.repository.CategoryRepository;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.Objects;
import java.util.Optional;

/**
 * {@link CategoryRepository}'nin JDBC uygulaması ({@code categories} tablosu).
 *
 * <p>{@link JdbcPublisherRepository} ile aynı kalıbı izler; fark yalnızca tablo ve etikettir.
 * Bir kitaba bağlı kategori silinmeye çalışılırsa veritabanı {@code book_categories} üzerindeki
 * {@code ON DELETE RESTRICT} kuralıyla reddeder ve bu, {@code BusinessRuleException} olur.</p>
 */
public final class JdbcCategoryRepository extends AbstractJdbcRepository<Category>
        implements CategoryRepository {

    private static final String LABEL = "Kategori";

    /**
     * @param pool bağlantı havuzu
     */
    public JdbcCategoryRepository(ConnectionPool pool) {
        super(pool, "categories", LABEL, JdbcCategoryRepository::mapRow);
    }

    @Override
    public Optional<Category> findByName(String name) {
        Objects.requireNonNull(name, "name");
        return findOne("SELECT * FROM categories WHERE name = ?", ps -> ps.setString(1, name));
    }

    @Override
    public boolean existsByName(String name) {
        Objects.requireNonNull(name, "name");
        return exists("SELECT EXISTS (SELECT 1 FROM categories WHERE name = ?)",
                ps -> ps.setString(1, name));
    }

    @Override
    protected Category insert(Connection connection, Category category) throws SQLException {
        String sql = "INSERT INTO categories (name) VALUES (?) RETURNING id, created_at, updated_at";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, category.getName());
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                mapBaseColumns(category, rs);
                return category;
            }
        }
    }

    @Override
    protected Category update(Connection connection, Category category) throws SQLException {
        String sql = "UPDATE categories SET name = ? WHERE id = ? RETURNING updated_at";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, category.getName());
            ps.setLong(2, category.getId());
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    throw new NotFoundException(LABEL, category.getId());
                }
                category.setUpdatedAt(rs.getObject("updated_at", LocalDateTime.class));
                return category;
            }
        }
    }

    private static Category mapRow(ResultSet rs) throws SQLException {
        Category category = new Category();
        mapBaseColumns(category, rs);
        category.setName(rs.getString("name"));
        return category;
    }
}
