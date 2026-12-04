package com.library.repository.jdbc;

import com.library.config.AppProperties;
import com.library.config.ConnectionPool;
import com.library.config.DatabaseConfig;
import com.library.config.DatabaseMigrator;
import com.library.domain.exception.BusinessRuleException;
import com.library.domain.exception.NotFoundException;
import com.library.domain.model.Category;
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
 * Gerçek PostgreSQL üzerinde {@link JdbcCategoryRepository} davranışını sınar
 * (Docker gerekir; yoksa atlanır). Şema, Flyway migration'larıyla kurulur.
 */
@Testcontainers(disabledWithoutDocker = true)
class JdbcCategoryRepositoryIT {

    @Container
    private static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16-alpine");

    private static ConnectionPool pool;
    private JdbcCategoryRepository repository;

    @BeforeAll
    static void migrate() {
        pool = new ConnectionPool(new DatabaseConfig(
                POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword(),
                "CategoryRepoTestPool", 3, 1, 5_000, 0, 0, 0));
        new DatabaseMigrator(pool.getDataSource(),
                new AppProperties(new Properties(), Map.of(), new Properties(), Map.of())).migrate();
    }

    @AfterAll
    static void shutdown() {
        pool.close();
    }

    @BeforeEach
    void setUp() throws SQLException {
        run("TRUNCATE books, categories RESTART IDENTITY CASCADE");
        repository = new JdbcCategoryRepository(pool);
    }

    private static void run(String sql) throws SQLException {
        try (Connection c = pool.getConnection(); Statement s = c.createStatement()) {
            s.execute(sql);
        }
    }

    @Test
    void save_newCategory_assignsIdAndTimestamps() {
        Category saved = repository.save(new Category("Roman"));

        assertThat(saved.isNew()).isFalse();
        assertThat(saved.getCreatedAt()).isNotNull();
        assertThat(saved.getUpdatedAt()).isNotNull();
    }

    @Test
    void findById_returnsSavedCategory_andEmptyForUnknownId() {
        Category saved = repository.save(new Category("Bilim Kurgu"));

        assertThat(repository.findById(saved.getId())).contains(saved);
        assertThat(repository.findById(saved.getId()).orElseThrow().getName()).isEqualTo("Bilim Kurgu");
        assertThat(repository.findById(999_999L)).isEmpty();
    }

    @Test
    void findByNameAndExistsByName_workWithExactMatch() {
        repository.save(new Category("Tarih"));

        assertThat(repository.findByName("Tarih")).isPresent();
        assertThat(repository.existsByName("Tarih")).isTrue();
        assertThat(repository.findByName("tarih")).isEmpty();
        assertThat(repository.existsByName("Olmayan")).isFalse();
    }

    @Test
    void save_existingCategory_updatesNameAndUpdatedAt() throws InterruptedException {
        Category saved = repository.save(new Category("Eski Ad"));
        Thread.sleep(50);

        saved.setName("Yeni Ad");
        Category updated = repository.save(saved);

        assertThat(updated.getUpdatedAt()).isAfter(updated.getCreatedAt());
        assertThat(repository.findById(saved.getId()).orElseThrow().getName()).isEqualTo("Yeni Ad");
    }

    @Test
    void save_unknownId_throwsNotFoundException() {
        Category ghost = new Category("Hayalet");
        ghost.setId(999_999L);

        assertThatThrownBy(() -> repository.save(ghost)).isInstanceOf(NotFoundException.class);
    }

    @Test
    void save_duplicateName_throwsBusinessRuleException() {
        repository.save(new Category("Tekrar"));

        assertThatThrownBy(() -> repository.save(new Category("Tekrar")))
                .isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void deleteById_removesRecord_andReturnsFalseForUnknownId() {
        Category saved = repository.save(new Category("Silinecek"));

        assertThat(repository.deleteById(saved.getId())).isTrue();
        assertThat(repository.findById(saved.getId())).isEmpty();
        assertThat(repository.deleteById(saved.getId())).isFalse();
    }

    @Test
    void deleteById_whenLinkedToBook_throwsBusinessRuleException() throws SQLException {
        Category saved = repository.save(new Category("Kitabı Olan Kategori"));
        run("INSERT INTO books (title) VALUES ('Bir Kitap')");
        run("INSERT INTO book_categories (book_id, category_id) "
                + "SELECT b.id, c.id FROM books b, categories c "
                + "WHERE b.title = 'Bir Kitap' AND c.name = 'Kitabı Olan Kategori'");

        assertThatThrownBy(() -> repository.deleteById(saved.getId()))
                .isInstanceOf(BusinessRuleException.class);
        assertThat(repository.existsById(saved.getId())).isTrue();
    }

    @Test
    void findAllAndCount_returnRecordsOrderedById() {
        Category first = repository.save(new Category("B Kategori"));
        Category second = repository.save(new Category("A Kategori"));

        List<Category> all = repository.findAll();

        assertThat(all).containsExactly(first, second);
        assertThat(repository.count()).isEqualTo(2);
    }
}
