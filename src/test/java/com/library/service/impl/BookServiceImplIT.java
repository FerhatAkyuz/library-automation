package com.library.service.impl;

import com.library.config.AppProperties;
import com.library.config.ConnectionPool;
import com.library.config.DatabaseConfig;
import com.library.config.DatabaseMigrator;
import com.library.domain.enums.Role;
import com.library.domain.exception.AuthorizationException;
import com.library.domain.exception.BusinessRuleException;
import com.library.domain.exception.NotFoundException;
import com.library.domain.model.Author;
import com.library.domain.model.Book;
import com.library.domain.model.BookCopy;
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
class BookServiceImplIT {

    @Container
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16-alpine")
            .withDatabaseName("test")
            .withUsername("test")
            .withPassword("test");

    private static ConnectionPool pool;
    private static JdbcPublisherRepository publishers;
    private static JdbcAuthorRepository authors;
    private static JdbcCategoryRepository categories;
    private static JdbcBookCopyRepository copies;
    private static JdbcBookRepository books;
    private static final SessionContext SESSION = new SessionContext();
    private static BookServiceImpl service;

    @BeforeAll
    static void setUpClass() {
        DatabaseConfig config = new DatabaseConfig(
                POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword(),
                "BookServiceTestPool", 3, 1, 5_000, 0, 0, 0);
        pool = new ConnectionPool(config);
        new DatabaseMigrator(pool.getDataSource(),
                new AppProperties(new Properties(), Map.of(), new Properties(), Map.of())).migrate();
        JdbcTransactionManager tx = new JdbcTransactionManager(pool);
        publishers = new JdbcPublisherRepository(pool);
        authors = new JdbcAuthorRepository(pool);
        categories = new JdbcCategoryRepository(pool);
        copies = new JdbcBookCopyRepository(pool);
        books = new JdbcBookRepository(pool, tx);
        service = new BookServiceImpl(books, publishers, authors, categories, copies, tx, new Authorizer(SESSION));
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
        loginAs(Role.ADMIN);
    }

    private static void loginAs(Role role) {
        SESSION.start(new AuthenticatedUser(1L, "kullanici", "Kullanıcı", role));
    }

    private BookDetails details(String isbn, Long publisherId, List<Long> authorIds, List<Long> categoryIds) {
        return new BookDetails(isbn, "Temiz Kod", publisherId, 2008, "tr", 464, "Açıklama", authorIds, categoryIds);
    }

    @Test
    void createBook_persistsRelationsAndCanBeReadBack() {
        Publisher publisher = publishers.save(new Publisher("Kodlab"));
        Author a1 = authors.save(new Author("Robert Martin"));
        Author a2 = authors.save(new Author("Ikinci Yazar"));
        Category category = categories.save(new Category("Yazılım"));

        Book created = service.createBook(details("978-0-306-40615-7", publisher.getId(),
                List.of(a1.getId(), a2.getId()), List.of(category.getId())));

        Book loaded = service.getById(created.getId());
        assertEquals("9780306406157", loaded.getIsbn());
        assertEquals("Kodlab", loaded.getPublisher().getName());
        assertEquals(2, loaded.getAuthors().size());
        assertEquals(1, loaded.getCategories().size());
        assertTrue(service.findByIsbn("978-0-306-40615-7").isPresent());
        assertEquals(1, service.searchByTitle("temiz").size());
    }

    @Test
    void createBook_duplicateIsbn_isRejected() {
        service.createBook(details("978-0-306-40615-7", null, null, null));

        assertThrows(BusinessRuleException.class,
                () -> service.createBook(details("9780306406157", null, null, null)));
        assertEquals(1, service.listAll().size());
    }

    @Test
    void createBook_unknownAuthor_rollsBackWithoutPartialBook() {
        assertThrows(NotFoundException.class,
                () -> service.createBook(details(null, null, List.of(999L), null)));

        assertTrue(service.listAll().isEmpty());
    }

    @Test
    void updateBook_replacesRelations() {
        Author a1 = authors.save(new Author("Birinci"));
        Author a2 = authors.save(new Author("Ikinci"));
        Book created = service.createBook(details(null, null, List.of(a1.getId()), null));

        service.updateBook(created.getId(), details(null, null, List.of(a2.getId()), null));

        Book loaded = service.getById(created.getId());
        assertEquals(1, loaded.getAuthors().size());
        assertEquals("Ikinci", loaded.getAuthors().get(0).getFullName());
    }

    @Test
    void deleteBook_withCopiesIsRejected_withoutCopiesSucceeds() {
        Book withCopy = service.createBook(details(null, null, null, null));
        copies.save(new BookCopy(withCopy.getId(), "BC-9001"));
        Book plain = service.createBook(new BookDetails(null, "Kopyasız", null, null, null, null, null, null, null));

        assertThrows(BusinessRuleException.class, () -> service.deleteBook(withCopy.getId()));
        service.deleteBook(plain.getId());

        assertEquals(1, service.listAll().size());
        assertThrows(NotFoundException.class, () -> service.getById(plain.getId()));
    }

    @Test
    void member_canSearchButCannotCreate() {
        service.createBook(details(null, null, null, null));
        loginAs(Role.MEMBER);

        assertEquals(1, service.searchByTitle("Temiz").size());
        assertThrows(AuthorizationException.class, () -> service.createBook(details(null, null, null, null)));
    }
}
