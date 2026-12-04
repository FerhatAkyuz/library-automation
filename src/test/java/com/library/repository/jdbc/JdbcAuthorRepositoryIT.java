package com.library.repository.jdbc;

import com.library.config.AppProperties;
import com.library.config.ConnectionPool;
import com.library.config.DatabaseConfig;
import com.library.config.DatabaseMigrator;
import com.library.domain.exception.BusinessRuleException;
import com.library.domain.exception.NotFoundException;
import com.library.domain.model.Author;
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
 * Gerçek PostgreSQL üzerinde {@link JdbcAuthorRepository} davranışını sınar
 * (Docker gerekir; yoksa atlanır). Şema, Flyway migration'larıyla kurulur.
 */
@Testcontainers(disabledWithoutDocker = true)
class JdbcAuthorRepositoryIT {

    @Container
    private static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16-alpine");

    private static ConnectionPool pool;
    private JdbcAuthorRepository repository;

    @BeforeAll
    static void migrate() {
        pool = new ConnectionPool(new DatabaseConfig(
                POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword(),
                "AuthorRepoTestPool", 3, 1, 5_000, 0, 0, 0));
        new DatabaseMigrator(pool.getDataSource(),
                new AppProperties(new Properties(), Map.of(), new Properties(), Map.of())).migrate();
    }

    @AfterAll
    static void shutdown() {
        pool.close();
    }

    @BeforeEach
    void setUp() throws SQLException {
        run("TRUNCATE books, authors RESTART IDENTITY CASCADE");
        repository = new JdbcAuthorRepository(pool);
    }

    private static void run(String sql) throws SQLException {
        try (Connection c = pool.getConnection(); Statement s = c.createStatement()) {
            s.execute(sql);
        }
    }

    private static Author author(String name, String biography) {
        Author author = new Author(name);
        author.setBiography(biography);
        return author;
    }

    private static List<String> names(List<Author> authors) {
        return authors.stream().map(Author::getFullName).toList();
    }

    @Test
    void save_newAuthor_assignsIdAndTimestamps() {
        Author saved = repository.save(author("Orhan Pamuk", "Nobel ödüllü yazar."));

        assertThat(saved.isNew()).isFalse();
        assertThat(saved.getCreatedAt()).isNotNull();
        assertThat(saved.getUpdatedAt()).isNotNull();
    }

    @Test
    void findById_roundTripsBiography_includingNull() {
        Author withBio = repository.save(author("Yazar Bir", "Kısa özgeçmiş."));
        Author withoutBio = repository.save(author("Yazar İki", null));

        assertThat(repository.findById(withBio.getId()).orElseThrow().getBiography())
                .isEqualTo("Kısa özgeçmiş.");
        assertThat(repository.findById(withoutBio.getId()).orElseThrow().getBiography()).isNull();
        assertThat(repository.findById(999_999L)).isEmpty();
    }

    @Test
    void save_existingAuthor_updatesFieldsAndUpdatedAt() throws InterruptedException {
        Author saved = repository.save(author("Eski Ad", null));
        Thread.sleep(50);

        saved.setFullName("Yeni Ad");
        saved.setBiography("Eklenen biyografi.");
        Author updated = repository.save(saved);

        assertThat(updated.getUpdatedAt()).isAfter(updated.getCreatedAt());
        Author reloaded = repository.findById(saved.getId()).orElseThrow();
        assertThat(reloaded.getFullName()).isEqualTo("Yeni Ad");
        assertThat(reloaded.getBiography()).isEqualTo("Eklenen biyografi.");
    }

    @Test
    void save_unknownId_throwsNotFoundException() {
        Author ghost = new Author("Hayalet");
        ghost.setId(999_999L);

        assertThatThrownBy(() -> repository.save(ghost)).isInstanceOf(NotFoundException.class);
    }

    @Test
    void save_sameFullNameTwice_isAllowed_becauseNamesAreNotUnique() {
        Author first = repository.save(new Author("Ahmet Yılmaz"));
        Author second = repository.save(new Author("Ahmet Yılmaz"));

        assertThat(first.getId()).isNotEqualTo(second.getId());
        assertThat(repository.count()).isEqualTo(2);
    }

    @Test
    void findByFullName_returnsAllExactMatches() {
        repository.save(new Author("Ahmet Yılmaz"));
        repository.save(new Author("Ahmet Yılmaz"));
        repository.save(new Author("Ahmet Yılmazer"));

        assertThat(repository.findByFullName("Ahmet Yılmaz")).hasSize(2);
        assertThat(repository.findByFullName("ahmet yılmaz")).isEmpty();
        assertThat(repository.findByFullName("Olmayan")).isEmpty();
    }

    @Test
    void searchByFullName_isCaseInsensitiveContains() {
        repository.save(new Author("Orhan Pamuk"));
        repository.save(new Author("Sait Faik Abasiyanik"));
        repository.save(new Author("Orhan Kemal"));

        assertThat(names(repository.searchByFullName("orhan")))
                .containsExactly("Orhan Kemal", "Orhan Pamuk");
        assertThat(names(repository.searchByFullName("FAIK"))).containsExactly("Sait Faik Abasiyanik");
        assertThat(repository.searchByFullName("yok böyle biri")).isEmpty();
    }

    @Test
    void searchByFullName_treatsWildcardsAsPlainCharacters() {
        repository.save(new Author("100% Yazar"));
        repository.save(new Author("Ay_e Hanim"));
        repository.save(new Author("Ayse Hanim"));

        assertThat(names(repository.searchByFullName("%"))).containsExactly("100% Yazar");
        assertThat(names(repository.searchByFullName("ay_e"))).containsExactly("Ay_e Hanim");
    }

    @Test
    void deleteById_removesRecord_andReturnsFalseForUnknownId() {
        Author saved = repository.save(new Author("Silinecek"));

        assertThat(repository.deleteById(saved.getId())).isTrue();
        assertThat(repository.findById(saved.getId())).isEmpty();
        assertThat(repository.deleteById(saved.getId())).isFalse();
    }

    @Test
    void deleteById_whenLinkedToBook_throwsBusinessRuleException() throws SQLException {
        Author saved = repository.save(new Author("Kitabı Olan Yazar"));
        run("INSERT INTO books (title) VALUES ('Bir Kitap')");
        run("INSERT INTO book_authors (book_id, author_id) "
                + "SELECT b.id, a.id FROM books b, authors a "
                + "WHERE b.title = 'Bir Kitap' AND a.full_name = 'Kitabı Olan Yazar'");

        assertThatThrownBy(() -> repository.deleteById(saved.getId()))
                .isInstanceOf(BusinessRuleException.class);
        assertThat(repository.existsById(saved.getId())).isTrue();
    }

    @Test
    void findAllAndCount_returnRecordsOrderedById() {
        Author first = repository.save(new Author("B Yazar"));
        Author second = repository.save(new Author("A Yazar"));

        assertThat(repository.findAll()).containsExactly(first, second);
        assertThat(repository.count()).isEqualTo(2);
    }
}
