package com.library.repository.jdbc;

import com.library.config.ConnectionPool;
import com.library.domain.exception.NotFoundException;
import com.library.domain.model.Publisher;
import com.library.repository.PublisherRepository;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.Objects;
import java.util.Optional;

/**
 * {@link PublisherRepository}'nin JDBC uygulaması ({@code publishers} tablosu).
 *
 * <p>Ortak işleri {@link AbstractJdbcRepository} yapar; bu sınıf yalnızca yayınevine özgü
 * üç şeyi bilir: satırın nesneye çevrilmesi, INSERT ve UPDATE sorguları, adla arama.</p>
 *
 * <p>Veritabanı ürettiği {@code id}, {@code created_at} ve {@code updated_at} değerlerini
 * {@code RETURNING} ile aynı sorguda döndürür; ek bir okuma sorgusuna gerek kalmaz.</p>
 */
public final class JdbcPublisherRepository extends AbstractJdbcRepository<Publisher>
        implements PublisherRepository {

    private static final String LABEL = "Yayınevi";

    /**
     * @param pool bağlantı havuzu
     */
    public JdbcPublisherRepository(ConnectionPool pool) {
        super(pool, "publishers", LABEL, JdbcPublisherRepository::mapRow);
    }

    @Override
    public Optional<Publisher> findByName(String name) {
        Objects.requireNonNull(name, "name");
        return findOne("SELECT * FROM publishers WHERE name = ?", ps -> ps.setString(1, name));
    }

    @Override
    public boolean existsByName(String name) {
        Objects.requireNonNull(name, "name");
        return exists("SELECT EXISTS (SELECT 1 FROM publishers WHERE name = ?)",
                ps -> ps.setString(1, name));
    }

    @Override
    protected Publisher insert(Connection connection, Publisher publisher) throws SQLException {
        String sql = "INSERT INTO publishers (name) VALUES (?) RETURNING id, created_at, updated_at";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, publisher.getName());
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                mapBaseColumns(publisher, rs);
                return publisher;
            }
        }
    }

    @Override
    protected Publisher update(Connection connection, Publisher publisher) throws SQLException {
        String sql = "UPDATE publishers SET name = ? WHERE id = ? RETURNING updated_at";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, publisher.getName());
            ps.setLong(2, publisher.getId());
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    throw new NotFoundException(LABEL, publisher.getId());
                }
                publisher.setUpdatedAt(rs.getObject("updated_at", LocalDateTime.class));
                return publisher;
            }
        }
    }

    private static Publisher mapRow(ResultSet rs) throws SQLException {
        Publisher publisher = new Publisher();
        mapBaseColumns(publisher, rs);
        publisher.setName(rs.getString("name"));
        return publisher;
    }
}
