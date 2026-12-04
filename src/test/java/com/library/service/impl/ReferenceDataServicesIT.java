package com.library.service.impl;

import com.library.config.AppProperties;
import com.library.config.ConnectionPool;
import com.library.config.DatabaseConfig;
import com.library.config.DatabaseMigrator;
import com.library.domain.enums.Role;
import com.library.domain.exception.BusinessRuleException;
import com.library.domain.model.Author;
import com.library.domain.model.Category;
import com.library.domain.model.Publisher;
import com.library.dto.BookDetails;
import com.library.repository.jdbc.JdbcAuthorRepository;
import com.library.repository.jdbc.JdbcBookCopyRepository;
import com.library.repository.jdbc.JdbcBookRepository;
import com.library.repository.jdbc.JdbcCategoryRepository;
import com.library.repository.jdbc.JdbcPublisherRepository;
import com.library.repository.jdbc.JdbcTransactionManager;
import com.library.security.AuthenticatedUser;
import com.library.security.Authorizer;
import com.library.security.SessionContext;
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

import static org.junit.jupiter.api.Assertions.*;

@Testcontainers(disabledWithoutDocker = true)
class ReferenceDataServicesIT {

    @Container
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16-alpine")
            .withDatabaseName("test")
            .withUsername("test")
            .withPassword("test");

    private static ConnectionPool pool;
    private static final SessionContext SESSION = new SessionContext();
    private static AuthorServiceImpl authors;
    private static CategoryServiceImpl categories;
    private static PublisherServiceImpl publishers;
    private static BookServiceImpl books;

    @BeforeAll
    static void setUpClass() {
        DatabaseConfig config = new DatabaseConfig(
                POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword(),
                "ReferenceDataTestPool", 3, 1, 5_000, 0, 0, 0);
        pool = new ConnectionPool(config);
        new DatabaseMigrator(pool.getDataSource(),
                new AppProperties(new Properties(), Map.of(), new Properties(), Map.of())).migrate();
        JdbcTransactionManager tx = new JdbcTransactionManager(pool);
        JdbcAuthorRepository authorRepo = new JdbcAuthorRepository(pool);
        JdbcCategoryRepository categoryRepo = new JdbcCategoryRepository(pool);
        JdbcPublisherRepository publisherRepo = new JdbcPublisherRepository(pool);
        JdbcBookRepository bookRepo = new JdbcBookRepository(pool, tx);
        Authorizer authorizer = new Authorizer(SESSION);
        authors = new AuthorServiceImpl(authorRepo, bookRepo, tx, authorizer);
        categories = new CategoryServiceImpl(categoryRepo, bookRepo, tx, authorizer);
        publishers = new PublisherServiceImpl(publisherRepo, bookRepo, tx, authorizer);
        books = new BookServiceImpl(bookRepo, publisherRepo, authorRepo, categoryRepo,
                new JdbcBookCopyRepository(pool), tx, authorizer);
    }

    @AfterAll
    static void tearDownClass() {
        if (pool != null) {
            pool.close();
        }
    }

    @BeforeEach
    void setUp() throws SQLException {
        try (Connection conn = pool.getConnection();
             Statement stmt = conn.createStatement()) {
            stmt.execute("TRUNCATE TABLE loans, book_copies, books, book_authors, book_categories, "
                    + "authors, categories, publishers, members, users RESTART IDENTITY CASCADE");
        }
        SESSION.start(new AuthenticatedUser(1L, "admin", "Yönetici", Role.ADMIN));
    }

    @Test
    void categoryAndPublisher_uniqueNamesAreEnforcedAndRenameWorks() {
        Category category = categories.createCategory("Roman");
        categories.createCategory("Bilim");
        Publisher publisher = publishers.createPublisher("Kodlab");

        assertThrows(BusinessRuleException.class, () -> categories.createCategory("Roman"));
        assertThrows(BusinessRuleException.class, () -> categories.renameCategory(category.getId(), "Bilim"));
        assertThrows(BusinessRuleException.class, () -> publishers.createPublisher("Kodlab"));

        assertEquals("Edebiyat", categories.renameCategory(category.getId(), "Edebiyat").getName());
        assertEquals("Kodlab Yayınları", publishers.renamePublisher(publisher.getId(), "Kodlab Yayınları").getName());
        assertEquals(2, categories.listAll().size());
    }

    @Test
    void authors_allowSameNameAndSupportSearch() {
        authors.createAuthor("Ali Veli", null);
        authors.createAuthor("Ali Veli", "Başka kişi");
        authors.createAuthor("Ayşe Fatma", null);

        assertEquals(3, authors.listAll().size());
        assertEquals(2, authors.searchByName("ali").size());
    }

    @Test
    void delete_isBlockedWhileBooksReferenceTheRecord_thenAllowed() {
        Author author = authors.createAuthor("Yazar Bir", null);
        Category category = categories.createCategory("Teknik");
        Publisher publisher = publishers.createPublisher("Yayın Bir");
        Long bookId = books.createBook(new BookDetails(null, "Kitap", publisher.getId(), null, null, null, null,
                List.of(author.getId()), List.of(category.getId()))).getId();

        assertThrows(BusinessRuleException.class, () -> authors.deleteAuthor(author.getId()));
        assertThrows(BusinessRuleException.class, () -> categories.deleteCategory(category.getId()));
        assertThrows(BusinessRuleException.class, () -> publishers.deletePublisher(publisher.getId()));

        books.deleteBook(bookId);

        authors.deleteAuthor(author.getId());
        categories.deleteCategory(category.getId());
        publishers.deletePublisher(publisher.getId());
        assertTrue(authors.listAll().isEmpty());
        assertTrue(categories.listAll().isEmpty());
        assertTrue(publishers.listAll().isEmpty());
    }
}
