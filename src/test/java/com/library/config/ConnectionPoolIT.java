package com.library.config;

import com.library.domain.exception.DataAccessException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Entegrasyon testi: gerçek bir PostgreSQL konteynerine bağlanır (Docker gerekir).
 * Docker çalışmıyorsa test atlanır, build kırılmaz.
 */
@Testcontainers(disabledWithoutDocker = true)
class ConnectionPoolIT {

    @Container
    private static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16-alpine");

    private ConnectionPool pool;

    @BeforeEach
    void setUp() {
        pool = new ConnectionPool(new DatabaseConfig(
                POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword(),
                "TestPool", 3, 1, 5_000, 0, 0, 0));
    }

    @AfterEach
    void tearDown() {
        pool.close();
    }

    @Test
    void getConnection_canRunAQuery() throws SQLException {
        try (Connection connection = pool.getConnection();
             Statement statement = connection.createStatement();
             ResultSet rs = statement.executeQuery("SELECT 1")) {
            assertThat(rs.next()).isTrue();
            assertThat(rs.getInt(1)).isEqualTo(1);
        }
    }

    @Test
    void isHealthy_isTrueWhilePoolIsOpen() {
        assertThat(pool.isHealthy()).isTrue();
    }

    @Test
    void afterClose_poolIsUnusableAndReportsUnhealthy() {
        pool.close();

        assertThat(pool.isHealthy()).isFalse();
        assertThatThrownBy(() -> pool.getConnection()).isInstanceOf(DataAccessException.class);
    }

    @Test
    void wrongPassword_failsFastWithDataAccessException() {
        DatabaseConfig wrong = new DatabaseConfig(
                POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), "wrong-password",
                "WrongPool", 2, 1, 1_000, 0, 0, 0);

        assertThatThrownBy(() -> new ConnectionPool(wrong)).isInstanceOf(DataAccessException.class);
    }
}
