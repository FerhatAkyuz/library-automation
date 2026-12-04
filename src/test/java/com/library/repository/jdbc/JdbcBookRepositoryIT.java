package com.library.repository.jdbc;

import com.library.config.AppProperties;
import com.library.config.ConnectionPool;
import com.library.config.DatabaseConfig;
import com.library.config.DatabaseMigrator;
import com.library.domain.exception.BusinessRuleException;
import com.library.domain.exception.NotFoundException;
import com.library.domain.exception.ValidationException;
import com.library.domain.model.Author;
import com.library.domain.model.Book;
import com.library.domain.model.Category;
import com.library.domain.model.Publisher;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.List;
import java.util.Map;
import java.util.Properties;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Gerçek PostgreSQL üzerinde {@link JdbcBookRepository} davranışını sınar (Docker gerekir; yoksa
 * atlanır): ilişkilerin kaydı ve okunması, toplu yükleme, atomiklik, aramalar, silme.
 */
@Testcontainers(disabledWithoutDocker = true)
class JdbcBookRepositoryIT {

    private static final String ISBN_A = "9780134685991";
    private static final String ISBN_B = "9780132350884";

    @Container
    private static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16-alpine");

    private static ConnectionPool pool;
    private JdbcPublisherRepository publishers;
    private JdbcAuthorRepository authors;
    private JdbcCategoryRepository categories;
    private JdbcBookRepository books;

    @BeforeAll
    static void migrate() {
        pool = new ConnectionPool(new DatabaseConfig(
                POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword(),
                "BookRepoTestPool", 3, 1, 5_000, 0, 0, 0));
        new DatabaseMigrator(pool.getDataSource(),
                new AppProperties(new Properties(), Map.of(), new Properties(), Map.of())).migrate();
    }

    @AfterAll
    static void shutdown() {
        pool.close();
    }

    @BeforeEach
    void setUp() throws SQLException {
        run("TRUNCATE books, publishers, authors, categories RESTART IDENTITY CASCADE");
        publishers = new JdbcPublisherRepository(pool);
        authors = new JdbcAuthorRepository(pool);
        categories = new JdbcCategoryRepository(pool);
        books = new JdbcBookRepository(pool, new JdbcTransactionManager(pool));
    }

    private static void run(String sql) throws SQLException {
        try (Connection c = pool.getConnection(); Statement s = c.createStatement()) {
            s.execute(sql);
        }
    }

    private static long countRows(String table) throws SQLException {
        try (Connection c = pool.getConnection(); Statement s = c.createStatement();
             ResultSet rs = s.executeQuery("SELECT count(*) FROM " + table)) {
            rs.next();
            return rs.getLong(1);
        }
    }

    private static List<String> authorNames(Book book) {
        return book.getAuthors().stream().map(Author::getFullName).toList();
    }

    // ---------------------------------------------------------------- Kaydetme ve okuma

    @Test
    void save_newBookWithAllRelations_isFullyReadBack() {
        Publisher publisher = publishers.save(new Publisher("Pearson"));
        Author joshua = authors.save(new Author("Joshua Bloch"));
        Author ada = authors.save(new Author("Ada Yazar"));
        Category programming = categories.save(new Category("Programlama"));
        Category java = categories.save(new Category("Java"));

        Book book = new Book(ISBN_A, "Effective Java");
        book.setPublisher(publisher);
        book.setPublishYear(2018);
        book.setLanguage("English");
        book.setPageCount(412);
        book.setDescription("Java için en iyi uygulamalar.");
        book.addAuthor(joshua);
        book.addAuthor(ada);
        book.addCategory(programming);
        book.addCategory(java);

        Book saved = books.save(book);

        assertThat(saved.isNew()).isFalse();
        assertThat(saved.getCreatedAt()).isNotNull();
        Book loaded = books.findById(saved.getId()).orElseThrow();
        assertThat(loaded.getIsbn()).isEqualTo(ISBN_A);
        assertThat(loaded.getTitle()).isEqualTo("Effective Java");
        assertThat(loaded.getPublishYear()).isEqualTo(2018);
        assertThat(loaded.getLanguage()).isEqualTo("English");
        assertThat(loaded.getPageCount()).isEqualTo(412);
        assertThat(loaded.getDescription()).isEqualTo("Java için en iyi uygulamalar.");
        assertThat(loaded.getPublisher().getName()).isEqualTo("Pearson");
        assertThat(authorNames(loaded)).containsExactly("Ada Yazar", "Joshua Bloch");
        assertThat(loaded.getCategories()).extracting(Category::getName).containsExactly("Java", "Programlama");
    }

    @Test
    void save_bookWithoutOptionalFieldsOrRelations_roundTripsNullsAndEmptyLists() {
        Book saved = books.save(new Book("Sadece Başlık"));

        Book loaded = books.findById(saved.getId()).orElseThrow();
        assertThat(loaded.getIsbn()).isNull();
        assertThat(loaded.getPublisher()).isNull();
        assertThat(loaded.getPublishYear()).isNull();
        assertThat(loaded.getPageCount()).isNull();
        assertThat(loaded.getAuthors()).isEmpty();
        assertThat(loaded.getCategories()).isEmpty();
    }

    @Test
    void findById_unknownId_returnsEmpty() {
        assertThat(books.findById(999_999L)).isEmpty();
    }

    @Test
    void findAll_loadsRelationsOfEachBookCorrectly_withBatchLoading() {
        Publisher publisher = publishers.save(new Publisher("Yayınevi"));
        Author first = authors.save(new Author("Birinci Yazar"));
        Author second = authors.save(new Author("İkinci Yazar"));
        Category category = categories.save(new Category("Kategori"));

        Book one = new Book(ISBN_A, "Kitap Bir");
        one.setPublisher(publisher);
        one.addAuthor(first);
        one.addCategory(category);
        Book two = new Book(ISBN_B, "Kitap İki");
        two.addAuthor(second);
        Book three = new Book("Kitap Üç");
        books.save(one);
        books.save(two);
        books.save(three);

        List<Book> all = books.findAll();

        assertThat(all).extracting(Book::getTitle).containsExactly("Kitap Bir", "Kitap İki", "Kitap Üç");
        assertThat(authorNames(all.get(0))).containsExactly("Birinci Yazar");
        assertThat(all.get(0).getPublisher().getName()).isEqualTo("Yayınevi");
        assertThat(all.get(0).getCategories()).hasSize(1);
        assertThat(authorNames(all.get(1))).containsExactly("İkinci Yazar");
        assertThat(all.get(1).getPublisher()).isNull();
        assertThat(all.get(1).getCategories()).isEmpty();
        assertThat(all.get(2).getAuthors()).isEmpty();
        assertThat(books.count()).isEqualTo(3);
    }

    // ---------------------------------------------------------------- Güncelleme

    @Test
    void save_existingBook_replacesRelationsAndUpdatesColumns() throws InterruptedException {
        Publisher publisher = publishers.save(new Publisher("Eski Yayınevi"));
        Author keep = authors.save(new Author("Kalan Yazar"));
        Author drop = authors.save(new Author("Çıkan Yazar"));
        Author add = authors.save(new Author("Eklenen Yazar"));
        Category category = categories.save(new Category("Kategori"));

        Book book = new Book(ISBN_A, "İlk Başlık");
        book.setPublisher(publisher);
        book.addAuthor(keep);
        book.addAuthor(drop);
        book.addCategory(category);
        Book saved = books.save(book);
        Thread.sleep(50);

        saved.setTitle("Yeni Başlık");
        saved.setPublisher(null);
        saved.setAuthors(List.of(keep, add));
        saved.setCategories(List.of());
        Book updated = books.save(saved);

        assertThat(updated.getUpdatedAt()).isAfter(updated.getCreatedAt());
        Book reloaded = books.findById(saved.getId()).orElseThrow();
        assertThat(reloaded.getTitle()).isEqualTo("Yeni Başlık");
        assertThat(reloaded.getPublisher()).isNull();
        assertThat(authorNames(reloaded)).containsExactly("Eklenen Yazar", "Kalan Yazar");
        assertThat(reloaded.getCategories()).isEmpty();
    }

    @Test
    void save_unknownId_throwsNotFoundException() {
        Book ghost = new Book("Hayalet");
        ghost.setId(999_999L);

        assertThatThrownBy(() -> books.save(ghost)).isInstanceOf(NotFoundException.class);
    }

    // ---------------------------------------------------------------- Doğrulama ve atomiklik

    @Test
    void save_withUnsavedReferences_throwsValidationException_andWritesNothing() throws SQLException {
        Book withNewAuthor = new Book("Kitap");
        withNewAuthor.addAuthor(new Author("Kaydedilmemiş"));
        Book withNewPublisher = new Book("Kitap 2");
        withNewPublisher.setPublisher(new Publisher("Kaydedilmemiş Yayınevi"));
        Book withNewCategory = new Book("Kitap 3");
        withNewCategory.addCategory(new Category("Kaydedilmemiş Kategori"));

        assertThatThrownBy(() -> books.save(withNewAuthor)).isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> books.save(withNewPublisher)).isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> books.save(withNewCategory)).isInstanceOf(ValidationException.class);
        assertThat(countRows("books")).isZero();
    }

    @Test
    void save_duplicateIsbn_throwsBusinessRuleException_evenWhenWrittenWithHyphens() {
        books.save(new Book(ISBN_A, "Birinci"));

        assertThatThrownBy(() -> books.save(new Book("978-0-13-468599-1", "İkinci")))
                .isInstanceOf(BusinessRuleException.class);
        assertThat(books.count()).isEqualTo(1);
    }

    @Test
    void save_newBook_isAtomic_whenRelationInsertFails() throws SQLException {
        Author ghost = new Author("Veritabanında Yok");
        ghost.setId(987_654_321L);
        Book book = new Book(ISBN_A, "Yarım Kalmamalı");
        book.addAuthor(ghost);

        assertThatThrownBy(() -> books.save(book)).isInstanceOf(BusinessRuleException.class);

        assertThat(countRows("books")).isZero();
        assertThat(countRows("book_authors")).isZero();
    }

    @Test
    void save_existingBook_isAtomic_whenRelationInsertFails_andKeepsOldState() {
        Author original = authors.save(new Author("Asıl Yazar"));
        Book book = new Book(ISBN_A, "Asıl Başlık");
        book.addAuthor(original);
        Book saved = books.save(book);

        Author ghost = new Author("Veritabanında Yok");
        ghost.setId(987_654_321L);
        saved.setTitle("Bozuk Başlık");
        saved.setAuthors(List.of(original, ghost));
        assertThatThrownBy(() -> books.save(saved)).isInstanceOf(BusinessRuleException.class);

        Book reloaded = books.findById(saved.getId()).orElseThrow();
        assertThat(reloaded.getTitle()).isEqualTo("Asıl Başlık");
        assertThat(authorNames(reloaded)).containsExactly("Asıl Yazar");
    }

    // ---------------------------------------------------------------- Aramalar

    @Test
    void findByIsbn_andExistsByIsbn_acceptHyphenatedInput() {
        books.save(new Book(ISBN_A, "Effective Java"));

        assertThat(books.findByIsbn("978-0-13-468599-1")).isPresent();
        assertThat(books.existsByIsbn(ISBN_A)).isTrue();
        assertThat(books.existsByIsbn(ISBN_B)).isFalse();
        assertThat(books.findByIsbn("   ")).isEmpty();
        assertThatThrownBy(() -> books.findByIsbn("123")).isInstanceOf(ValidationException.class);
    }

    @Test
    void searchByTitle_isCaseInsensitiveContains_andEscapesWildcards() {
        books.save(new Book("Java ile Programlama"));
        books.save(new Book("Python'a Giriş"));
        books.save(new Book("%100 Başarı"));
        books.save(new Book("Ay_ışığı"));
        books.save(new Book("Ayışığı"));

        assertThat(books.searchByTitle("java")).extracting(Book::getTitle).containsExactly("Java ile Programlama");
        assertThat(books.searchByTitle("%")).extracting(Book::getTitle).containsExactly("%100 Başarı");
        assertThat(books.searchByTitle("ay_")).extracting(Book::getTitle).containsExactly("Ay_ışığı");
        assertThat(books.searchByTitle("yok böyle kitap")).isEmpty();
    }

    @Test
    void findByAuthorCategoryAndPublisher_returnOnlyMatchingBooks_fullyLoaded() {
        Publisher publisher = publishers.save(new Publisher("Yayınevi"));
        Author author = authors.save(new Author("Yazar"));
        Author other = authors.save(new Author("Diğer Yazar"));
        Category category = categories.save(new Category("Kategori"));

        Book mine = new Book("Benim Kitabım");
        mine.setPublisher(publisher);
        mine.addAuthor(author);
        mine.addAuthor(other);
        mine.addCategory(category);
        Book others = new Book("Başkasının Kitabı");
        others.addAuthor(other);
        books.save(mine);
        books.save(others);

        List<Book> byAuthor = books.findByAuthorId(author.getId());
        assertThat(byAuthor).extracting(Book::getTitle).containsExactly("Benim Kitabım");
        assertThat(authorNames(byAuthor.get(0))).containsExactly("Diğer Yazar", "Yazar");
        assertThat(books.findByAuthorId(other.getId())).hasSize(2);
        assertThat(books.findByCategoryId(category.getId())).extracting(Book::getTitle)
                .containsExactly("Benim Kitabım");
        assertThat(books.findByPublisherId(publisher.getId())).extracting(Book::getTitle)
                .containsExactly("Benim Kitabım");
        assertThat(books.findByPublisherId(999_999L)).isEmpty();
    }

    // ---------------------------------------------------------------- Silme

    @Test
    void deleteById_removesBookAndItsLinks_butKeepsAuthorsAndCategories() throws SQLException {
        Author author = authors.save(new Author("Kalıcı Yazar"));
        Category category = categories.save(new Category("Kalıcı Kategori"));
        Book book = new Book("Silinecek Kitap");
        book.addAuthor(author);
        book.addCategory(category);
        Book saved = books.save(book);

        assertThat(books.deleteById(saved.getId())).isTrue();

        assertThat(books.findById(saved.getId())).isEmpty();
        assertThat(countRows("book_authors")).isZero();
        assertThat(countRows("book_categories")).isZero();
        assertThat(authors.existsById(author.getId())).isTrue();
        assertThat(categories.existsById(category.getId())).isTrue();
        assertThat(books.deleteById(saved.getId())).isFalse();
    }
}
