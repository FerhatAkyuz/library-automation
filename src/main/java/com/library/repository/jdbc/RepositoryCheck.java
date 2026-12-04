package com.library.repository.jdbc;

import com.library.config.AppProperties;
import com.library.config.ConnectionPool;
import com.library.config.DatabaseConfig;
import com.library.config.DatabaseMigrator;
import com.library.domain.exception.AppException;
import com.library.domain.exception.BusinessRuleException;
import com.library.domain.model.Author;
import com.library.domain.model.Book;
import com.library.domain.model.Category;
import com.library.domain.model.Publisher;
import com.library.repository.AuthorRepository;
import com.library.repository.BookRepository;
import com.library.repository.CategoryRepository;
import com.library.repository.PublisherRepository;

import java.util.List;

/**
 * Geliştirme sırasında JDBC repository'lerini gerçek veritabanında deneyen küçük araç
 * (Docker/Testcontainers gerektirmez). Uygulamanın parçası değildir. Kendi oluşturduğu
 * kayıtları sonunda siler; birden çok kez çalıştırılabilir.
 *
 * <p>Kapsam: {@link JdbcPublisherRepository}, {@link JdbcAuthorRepository},
 * {@link JdbcCategoryRepository}, {@link JdbcBookRepository} (ilişkiler ve atomiklik dahil).</p>
 *
 * <p>Çalıştırma: {@code mvn compile org.codehaus.mojo:exec-maven-plugin:3.5.0:java
 * "-Dexec.mainClass=com.library.repository.jdbc.RepositoryCheck"}</p>
 *
 * <p>Windows konsolunda Türkçe karakterler bozulabildiği için çıktı ASCII yazılmıştır.</p>
 */
public final class RepositoryCheck {

    private RepositoryCheck() {
        // Yalnızca main metodu içerir.
    }

    /**
     * @param args kullanılmaz
     */
    public static void main(String[] args) {
        try {
            AppProperties properties = AppProperties.load();
            try (ConnectionPool pool = new ConnectionPool(DatabaseConfig.from(properties))) {
                new DatabaseMigrator(pool.getDataSource(), properties).migrate();
                System.out.println("== Publisher ==");
                runPublisherScenario(new JdbcPublisherRepository(pool));
                System.out.println("== Author ==");
                runAuthorScenario(new JdbcAuthorRepository(pool));
                System.out.println("== Category ==");
                runCategoryScenario(new JdbcCategoryRepository(pool));
                System.out.println("== Book ==");
                runBookScenario(new JdbcBookRepository(pool, new JdbcTransactionManager(pool)),
                        new JdbcPublisherRepository(pool), new JdbcAuthorRepository(pool),
                        new JdbcCategoryRepository(pool));
            }
            System.out.println("SONUC: BASARILI");
        } catch (IllegalStateException | AppException e) {
            System.err.println("SONUC: BASARISIZ -> " + e.getMessage());
            if (e.getCause() != null) {
                System.err.println("Neden: " + e.getCause().getMessage());
            }
            System.exit(1);
        }
    }

    private static void runPublisherScenario(PublisherRepository repository) {
        String name = "Check Yayinevi " + System.currentTimeMillis();
        long countBefore = repository.count();

        Publisher saved = repository.save(new Publisher(name));
        Long id = saved.getId();
        try {
            step("1. INSERT        : id ve created_at atandi",
                    id != null && saved.getCreatedAt() != null && saved.getUpdatedAt() != null);
            step("2. findById      : kayit bulundu",
                    repository.findById(id).map(p -> name.equals(p.getName())).orElse(false));
            step("3. findByName    : kayit bulundu, existsByName=true",
                    repository.findByName(name).isPresent() && repository.existsByName(name));

            saved.setName(name + " (guncel)");
            Publisher updated = repository.save(saved);
            step("4. UPDATE        : updated_at ilerledi (created_at sabit)",
                    updated.getUpdatedAt().isAfter(updated.getCreatedAt()));
            step("5. findById      : yeni ad okundu",
                    repository.findById(id).map(p -> p.getName().endsWith("(guncel)")).orElse(false));

            boolean duplicateRejected = false;
            try {
                repository.save(new Publisher(name + " (guncel)"));
            } catch (BusinessRuleException e) {
                duplicateRejected = true;
            }
            step("6. Tekrar eden ad: BusinessRuleException ile reddedildi", duplicateRejected);
            step("7. count         : " + countBefore + " -> " + (countBefore + 1),
                    repository.count() == countBefore + 1);
        } finally {
            boolean deleted = repository.deleteById(id);
            System.out.println("  [temizlik] kayit silindi: " + deleted);
        }
        step("8. deleteById    : kayit artik yok", repository.findById(id).isEmpty());
    }

    private static void runAuthorScenario(AuthorRepository repository) {
        String token = "CheckYazar" + System.currentTimeMillis();
        long countBefore = repository.count();

        Author first = new Author(token + " Ada");
        first.setBiography("Deneme biyografisi");
        first = repository.save(first);
        // Yazar adi benzersiz degildir: ayni adla ikinci kayit kabul edilmelidir
        Author second = repository.save(new Author(token + " Ada"));
        Long firstId = first.getId();
        Long secondId = second.getId();
        try {
            step("1. INSERT        : id ve created_at atandi",
                    firstId != null && first.getCreatedAt() != null);
            step("2. findById      : biyografi dahil okundu",
                    repository.findById(firstId).map(a -> "Deneme biyografisi".equals(a.getBiography())).orElse(false));
            step("3. Ayni ad       : ikinci kayit kabul edildi (ad benzersiz degil)",
                    secondId != null && !secondId.equals(firstId));
            step("4. findByFullName: 2 kayit bulundu",
                    repository.findByFullName(token + " Ada").size() == 2);
            step("5. searchByFullName: kucuk harfle arama calisti",
                    repository.searchByFullName(token.toLowerCase()).size() == 2);

            first.setBiography(null);
            Author updated = repository.save(first);
            step("6. UPDATE        : updated_at ilerledi, biyografi NULL oldu",
                    updated.getUpdatedAt().isAfter(updated.getCreatedAt())
                            && repository.findById(firstId).orElseThrow().getBiography() == null);
            step("7. count         : " + countBefore + " -> " + (countBefore + 2),
                    repository.count() == countBefore + 2);
        } finally {
            boolean deletedFirst = repository.deleteById(firstId);
            boolean deletedSecond = repository.deleteById(secondId);
            System.out.println("  [temizlik] kayitlar silindi: " + (deletedFirst && deletedSecond));
        }
        step("8. deleteById    : kayitlar artik yok",
                repository.findById(firstId).isEmpty() && repository.findById(secondId).isEmpty());
    }

    private static void runCategoryScenario(CategoryRepository repository) {
        String name = "Check Kategori " + System.currentTimeMillis();
        long countBefore = repository.count();

        Category saved = repository.save(new Category(name));
        Long id = saved.getId();
        try {
            step("1. INSERT        : id ve created_at atandi",
                    id != null && saved.getCreatedAt() != null && saved.getUpdatedAt() != null);
            step("2. findById      : kayit bulundu",
                    repository.findById(id).map(c -> name.equals(c.getName())).orElse(false));
            step("3. findByName    : kayit bulundu, existsByName=true",
                    repository.findByName(name).isPresent() && repository.existsByName(name));

            saved.setName(name + " (guncel)");
            Category updated = repository.save(saved);
            step("4. UPDATE        : updated_at ilerledi (created_at sabit)",
                    updated.getUpdatedAt().isAfter(updated.getCreatedAt()));

            boolean duplicateRejected = false;
            try {
                repository.save(new Category(name + " (guncel)"));
            } catch (BusinessRuleException e) {
                duplicateRejected = true;
            }
            step("5. Tekrar eden ad: BusinessRuleException ile reddedildi", duplicateRejected);
            step("6. count         : " + countBefore + " -> " + (countBefore + 1),
                    repository.count() == countBefore + 1);
        } finally {
            boolean deleted = repository.deleteById(id);
            System.out.println("  [temizlik] kayit silindi: " + deleted);
        }
        step("7. deleteById    : kayit artik yok", repository.findById(id).isEmpty());
    }

    private static void runBookScenario(BookRepository books, PublisherRepository publishers,
                                        AuthorRepository authors, CategoryRepository categories) {
        String isbn = "9780306406157";
        // Onceki yarim kalmis bir calistirmadan kalinti varsa temizle
        books.findByIsbn(isbn).ifPresent(old -> books.deleteById(old.getId()));

        String token = String.valueOf(System.currentTimeMillis());
        Publisher publisher = publishers.save(new Publisher("Check Kitap Yayinevi " + token));
        Author author1 = authors.save(new Author("Check Yazar A " + token));
        Author author2 = authors.save(new Author("Check Yazar B " + token));
        Category category = categories.save(new Category("Check Kitap Kategori " + token));

        Book book = new Book(isbn, "Check Kitap " + token);
        book.setPublisher(publisher);
        book.setPublishYear(2020);
        book.setPageCount(321);
        book.addAuthor(author1);
        book.addAuthor(author2);
        book.addCategory(category);
        book = books.save(book);
        Long id = book.getId();
        try {
            step("1. INSERT        : id atandi, created_at dolu", id != null && book.getCreatedAt() != null);

            Book loaded = books.findById(id).orElseThrow();
            step("2. findById      : yayinevi, 2 yazar, 1 kategori yuklendi",
                    loaded.getPublisher() != null
                            && publisher.getName().equals(loaded.getPublisher().getName())
                            && loaded.getAuthors().size() == 2
                            && loaded.getCategories().size() == 1);
            step("3. findByIsbn    : tireli ISBN ile bulundu, existsByIsbn=true",
                    books.findByIsbn("978-0-306-40615-7").isPresent() && books.existsByIsbn(isbn));
            step("4. searchByTitle : kucuk harfle bulundu",
                    books.searchByTitle("check kitap " + token).size() == 1);
            step("5. findByAuthorId: yazarin kitabi bulundu",
                    books.findByAuthorId(author1.getId()).size() == 1);

            loaded.setAuthors(List.of(author2));
            loaded.setPublisher(null);
            Book updated = books.save(loaded);
            Book reloaded = books.findById(id).orElseThrow();
            step("6. UPDATE        : yazarlar degisti, yayinevi kaldirildi, updated_at ilerledi",
                    reloaded.getAuthors().size() == 1
                            && reloaded.getAuthors().get(0).getId().equals(author2.getId())
                            && reloaded.getPublisher() == null
                            && updated.getUpdatedAt().isAfter(updated.getCreatedAt()));

            // Atomiklik: veritabaninda olmayan yazar kimligi -> tum islem geri alinmali
            Author ghost = new Author("Hayalet");
            ghost.setId(987_654_321L);
            reloaded.setAuthors(List.of(author1, ghost));
            reloaded.setTitle("Check Kitap Bozuk");
            boolean rejected = false;
            try {
                books.save(reloaded);
            } catch (BusinessRuleException e) {
                rejected = true;
            }
            Book afterFailure = books.findById(id).orElseThrow();
            step("7. Atomiklik     : hatali guncelleme reddedildi ve geri alindi",
                    rejected
                            && afterFailure.getAuthors().size() == 1
                            && afterFailure.getTitle().startsWith("Check Kitap ")
                            && !afterFailure.getTitle().endsWith("Bozuk"));
        } finally {
            boolean deleted = books.deleteById(id);
            authors.deleteById(author1.getId());
            authors.deleteById(author2.getId());
            publishers.deleteById(publisher.getId());
            categories.deleteById(category.getId());
            System.out.println("  [temizlik] kitap ve bagli kayitlar silindi: " + deleted);
        }
        step("8. deleteById    : kitap artik yok", books.findById(id).isEmpty());
    }

    private static void step(String description, boolean passed) {
        if (!passed) {
            throw new IllegalStateException("Adim basarisiz: " + description);
        }
        System.out.println("  [OK] " + description);
    }
}
