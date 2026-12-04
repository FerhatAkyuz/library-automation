package com.library.repository.jdbc;

import com.library.config.ConnectionPool;
import com.library.domain.enums.Role;
import com.library.domain.exception.NotFoundException;
import com.library.domain.model.User;
import com.library.repository.UserRepository;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;

public final class JdbcUserRepository extends AbstractJdbcRepository<User> implements UserRepository {

    private static final String LABEL = "Kullanıcı";

    public JdbcUserRepository(ConnectionPool pool) {
        super(pool, "users", LABEL, JdbcUserRepository::mapRow);
    }

    @Override
    public Optional<User> findByUsername(String username) {
        Objects.requireNonNull(username, "username");
        return findOne("SELECT * FROM users WHERE username = ?",
                ps -> ps.setString(1, username.strip().toLowerCase(Locale.ROOT)));
    }

    @Override
    public boolean existsByUsername(String username) {
        Objects.requireNonNull(username, "username");
        return exists("SELECT EXISTS (SELECT 1 FROM users WHERE username = ?)",
                ps -> ps.setString(1, username.strip().toLowerCase(Locale.ROOT)));
    }

    @Override
    public long countActiveByRole(Role role) {
        Objects.requireNonNull(role, "role");
        return execute(LABEL + " sayısı okunamadı.", connection -> {
            try (PreparedStatement ps = connection.prepareStatement(
                    "SELECT count(*) FROM users WHERE role = ?::role_enum AND active = TRUE")) {
                ps.setString(1, role.name());
                try (ResultSet rs = ps.executeQuery()) {
                    rs.next();
                    return rs.getLong(1);
                }
            }
        });
    }

    @Override
    protected User insert(Connection connection, User user) throws SQLException {
        String sql = "INSERT INTO users (username, password_hash, full_name, role, active) "
                + "VALUES (?, ?, ?, ?::role_enum, ?) RETURNING id, created_at, updated_at";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            bindUserColumns(ps, user);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                mapBaseColumns(user, rs);
            }
        }
        return user;
    }

    @Override
    protected User update(Connection connection, User user) throws SQLException {
        String sql = "UPDATE users SET username = ?, password_hash = ?, full_name = ?, "
                + "role = ?::role_enum, active = ? WHERE id = ? RETURNING updated_at";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            bindUserColumns(ps, user);
            ps.setLong(6, user.getId());
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    throw new NotFoundException(LABEL, user.getId());
                }
                user.setUpdatedAt(rs.getObject("updated_at", LocalDateTime.class));
            }
        }
        return user;
    }

    private static void bindUserColumns(PreparedStatement ps, User user) throws SQLException {
        ps.setString(1, user.getUsername());
        ps.setString(2, user.getPasswordHash());
        ps.setString(3, user.getFullName());
        ps.setString(4, user.getRole().name());
        ps.setBoolean(5, user.isActive());
    }

    static User mapRow(ResultSet rs) throws SQLException {
        User user = new User();
        mapBaseColumns(user, rs);
        user.setUsername(rs.getString("username"));
        user.setPasswordHash(rs.getString("password_hash"));
        user.setFullName(rs.getString("full_name"));
        user.setRole(Role.valueOf(rs.getString("role")));
        user.setActive(rs.getBoolean("active"));
        return user;
    }
}
