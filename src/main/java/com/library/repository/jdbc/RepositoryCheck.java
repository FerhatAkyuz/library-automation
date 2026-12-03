package com.library.repository.jdbc;

import com.library.config.AppProperties;
import com.library.config.ConnectionPool;
import com.library.config.DatabaseConfig;
import com.library.config.DatabaseMigrator;
import com.library.domain.exception.AppException;
import com.library.domain.exception.BusinessRuleException;
import com.library.domain.model.Publisher;
import com.library.repository.PublisherRepository;

/**
 * Geliştirme sırasında {@link JdbcPublisherRepository}'yi gerçek veritabanında deneyen küçük
 * araç (Docker/Testcontainers gerektirmez). Uygulamanın parçası değildir. Kendi oluşturduğu
 * kaydı sonunda siler; birden çok kez çalıştırılabilir.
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
                runScenario(new JdbcPublisherRepository(pool));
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

    private static void runScenario(PublisherRepository repository) {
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

    private static void step(String description, boolean passed) {
        if (!passed) {
            throw new IllegalStateException("Adim basarisiz: " + description);
        }
        System.out.println("  [OK] " + description);
    }
}
