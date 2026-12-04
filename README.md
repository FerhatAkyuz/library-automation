# Library Automation

Moduler, test odakli Java Kutuphane Otomasyonu uygulamasi (Faz 1 tamamlandi, etiket: v0.1.0).

## Teknoloji Yigini
- Java 21 LTS, Apache Maven (Surefire, Failsafe, JaCoCo)
- PostgreSQL 16, Flyway, HikariCP, Testcontainers (postgres:16-alpine)

## Faz 1 Kapsami
- Domain modelleri (Book, Publisher, Author, Category, Book.normalizeIsbn) ve istisnalar (ValidationException, BusinessRuleException)
- ConnectionPool ve Flyway sema gecisleri
- AbstractJdbcRepository, JdbcPublisherRepository, JdbcAuthorRepository, JdbcCategoryRepository, JdbcBookRepository
- Thread'e bagli transaction altyapisi (TransactionManager, JdbcTransactionManager)
- RepositoryCheck ve birim/entegrasyon testleri
