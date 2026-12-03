package com.library.repository.jdbc;

import com.library.config.AppProperties;
import com.library.config.ConnectionPool;
import com.library.config.DatabaseConfig;
import com.library.config.DatabaseMigrator;
import com.library.domain.exception.BusinessRuleException;
import com.library.domain.exception.NotFoundException;
import com.library.domain.model.Publisher;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.List;
import java.util.Map;
import java.util.Properties;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Gerçek PostgreSQL üzerinde {@link JdbcPublisherRepository} davranışını sınar
 * (Docker gerekir; yoksa atlanır). Şema, Flyway migration'larıyla kurulur.
 */
@Testcontainers(disabledWithoutDocker = true)
class JdbcPublisherRepositoryIT {

    @Container
    private static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16-alpine");

    private static ConnectionPool pool;
    private JdbcPublisherRepository repository;

    @BeforeAll
    static void migrate() {
        pool = new ConnectionPool(new DatabaseConfig(
                POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword(),
                "PublisherRepoTestPool", 3, 1, 5_000, 0, 0, 0));
        new DatabaseMigrator(pool.getDataSource(),
                new AppProperties(new Properties(), Map.of(), new Properties(), Map.of())).migrate();
    }

    @AfterAll
    static void shutdown() {
        pool.close();
    }

    @BeforeEach
    void setUp() throws SQLException {
        run("TRUNCATE books, publishers RESTART IDENTITY CASCADE");
        repository = new JdbcPublisherRepository(pool);
    }

    private static void run(String sql) throws SQLException {
        try (Connection c = pool.getConnection(); Statement s = c.createStatement()) {
            s.execute(sql);
        }
    }

    @Test
    void save_newPublisher_assignsIdAndTimestamps() {
        Publisher saved = repository.save(new Publisher("Can Yayınları"));

        assertThat(saved.isNew()).isFalse();
        assertThat(saved.getId()).isNotNull();
        assertThat(saved.getCreatedAt()).isNotNull();
        assertThat(saved.getUpdatedAt()).isNotNull();
    }

    @Test
    void findById_returnsSavedPublisher() {
        Publisher saved = repository.save(new Publisher("İletişim Yayınları"));

        assertThat(repository.findById(saved.getId()))
                .isPresent()
                .get()
                .satisfies(found -> {
                    assertThat(found.getName()).isEqualTo("İletişim Yayınları");
                    assertThat(found).isEqualTo(saved);
                });
    }

    @Test
    void findById_unknownId_returnsEmpty() {
        assertThat(repository.findById(999_999L)).isEmpty();
    }

    @Test
    void findByNameAndExistsByName_workWithExactMatch() {
        repository.save(new Publisher("Metis"));

        assertThat(repository.findByName("Metis")).isPresent();
        assertThat(repository.existsByName("Metis")).isTrue();
        assertThat(repository.findByName("metis")).isEmpty();
        assertThat(repository.existsByName("Olmayan")).isFalse();
    }

    @Test
    void save_existingPublisher_updatesNameAndUpdatedAtButNotCreatedAt() throws InterruptedException {
        Publisher saved = repository.save(new Publisher("Eski Ad"));
        Thread.sleep(50);

        saved.setName("Yeni Ad");
        Publisher updated = repository.save(saved);

        assertThat(updated.getUpdatedAt()).isAfter(updated.getCreatedAt());
        Publisher reloaded = repository.findById(saved.getId()).orElseThrow();
        assertThat(reloaded.getName()).isEqualTo("Yeni Ad");
        assertThat(reloaded.getCreatedAt()).isEqualTo(saved.getCreatedAt());
    }

    @Test
    void save_unknownId_throwsNotFoundException() {
        Publisher ghost = new Publisher("Hayalet");
        ghost.setId(999_999L);

        assertThatThrownBy(() -> repository.save(ghost)).isInstanceOf(NotFoundException.class);
    }

    @Test
    void save_duplicateName_throwsBusinessRuleException() {
        repository.save(new Publisher("Tekrar"));

        assertThatThrownBy(() -> repository.save(new Publisher("Tekrar")))
                .isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void deleteById_removesRecord_andReturnsFalseForUnknownId() {
        Publisher saved = repository.save(new Publisher("Silinecek"));

        assertThat(repository.deleteById(saved.getId())).isTrue();
        assertThat(repository.findById(saved.getId())).isEmpty();
        assertThat(repository.deleteById(saved.getId())).isFalse();
    }

    @Test
    void deleteById_whenReferencedByBook_throwsBusinessRuleException() throws SQLException {
        Publisher saved = repository.save(new Publisher("Kitabı Olan Yayınevi"));
        run("INSERT INTO books (title, publisher_id) "
                + "SELECT 'Bir Kitap', id FROM publishers WHERE name = 'Kitabı Olan Yayınevi'");

        assertThatThrownBy(() -> repository.deleteById(saved.getId()))
                .isInstanceOf(BusinessRuleException.class);
        assertThat(repository.existsById(saved.getId())).isTrue();
    }

    @Test
    void findAllAndCount_returnRecordsOrderedById() {
        Publisher first = repository.save(new Publisher("B Yayınevi"));
        Publisher second = repository.save(new Publisher("A Yayınevi"));

        List<Publisher> all = repository.findAll();

        assertThat(all).containsExactly(first, second);
        assertThat(repository.count()).isEqualTo(2);
    }
}
