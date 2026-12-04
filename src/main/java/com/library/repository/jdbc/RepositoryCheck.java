package com.library.repository.jdbc;

import com.library.config.AppProperties;
import com.library.config.ConnectionPool;
import com.library.config.DatabaseConfig;
import com.library.config.DatabaseMigrator;
import com.library.domain.exception.AppException;
import com.library.domain.exception.BusinessRuleException;
import com.library.domain.model.Author;
import com.library.domain.model.Category;
import com.library.domain.model.Publisher;
import com.library.repository.AuthorRepository;
import com.library.repository.CategoryRepository;
import com.library.repository.PublisherRepository;

/**
 * Geliştirme sırasında JDBC repository'lerini gerçek veritabanında deneyen küçük araç
 * (Docker/Testcontainers gerektirmez). Uygulamanın parçası değildir. Kendi oluşturduğu
 * kayıtları sonunda siler; birden çok kez çalıştırılabilir.
 *
 * <p>Kapsam: {@link JdbcPublisherRepository}, {@link JdbcAuthorRepository},
 * {@link JdbcCategoryRepository}.</p>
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

    private static void step(String description, boolean passed) {
        if (!passed) {
            throw new IllegalStateException("Adim basarisiz: " + description);
        }
        System.out.println("  [OK] " + description);
    }
}
