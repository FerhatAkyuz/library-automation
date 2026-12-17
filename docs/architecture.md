# Mimari Genel Bakış (Faz 1)

## Katmanlar

```
service  ──►  repository (arayüz)  ◄──  repository.jdbc (uygulama)
   │                                          │
   └────────►  domain  ◄──────────────────────┘
                                   config (ConnectionPool, Flyway)
```

Bağımlılık yönü içeriye doğrudur: `domain` hiçbir katmana bağlı değildir; `service` yalnızca repository **arayüzlerini** bilir.

## Domain

- `BaseEntity`: kimlik, `createdAt`, `updatedAt`; eşitlik kimliğe dayanır.
- Varlıklar: `Book`, `BookCopy`, `Author`, `Category`, `Publisher`, `Member`, `Loan`.
- Enum'lar (`domain.enums`): `CopyStatus`, `LoanStatus`, `MembershipType`, `Role` vb. Adları PostgreSQL enum değerleriyle birebir aynıdır (`SchemaScriptTest` doğrular).
- İstisnalar: `ValidationException`, `BusinessRuleException`, `NotFoundException`, `DataAccessException`.
- `BookCopy` durum makinesi: AVAILABLE → LOANED → AVAILABLE; LOANED → RESERVED → LOANED; LOST ve DAMAGED ödünç verilemez.

## Altyapı

1. `ConnectionPool` (HikariCP) bağlantıyı, `DatabaseMigrator` (Flyway) şema sürümlemesini yönetir.
2. `JdbcTransactionManager`, `ConnectionPool` üzerinde thread başına açık transaction bağlantısı tutar. Başarıda commit, `RuntimeException`/`Error` durumunda rollback yapar; iç içe çağrılar dıştaki transaction'a katılır.
3. `AbstractJdbcRepository.execute()` açık transaction varsa aynı bağlantıyı kullanır, yoksa havuzdan kendi bağlantısını alır. `SQLException` çevirisi: 23505 ve 23503 → `BusinessRuleException`, diğerleri → `DataAccessException`.
4. `JdbcBookRepository` çoktan çoğa ilişkileri (`book_authors`, `book_categories`) eşitler ve toplu okuma yapar.

## Ödünç akışı (eşzamanlılık)

`LoanServiceImpl.borrowCopy` tek transaction içinde:

1. Üyeyi bulur, aktif olduğunu doğrular.
2. Nüshayı `findByIdForUpdate` (`SELECT ... FOR UPDATE`) ile kilitler.
3. Aktif ödünç var mı kontrol eder, `copy.markLoaned()` çağırır, nüshayı ve ödünç kaydını yazar.

Aynı nüshaya gelen ikinci istek kilitte bekler, commit sonrası güncel durumu görüp `BusinessRuleException` ile reddedilir. Veritabanı katmanında `uq_active_loan_per_copy` kısmi benzersiz indeksi ikinci güvence sağlar. `returnLoan` aynı kilidi kullanır. Tarih varsayılanları `java.time.Clock` üzerinden alınır.

## Kimlik doğrulama ve yetkilendirme (Faz 2)

```
AuthService ──► UserRepository, PasswordHasher (BCrypt) ──► SessionContext
Servisler  ──► Authorizer ──► SessionContext (oturumdaki AuthenticatedUser)
```

- `PasswordHasher` arayüzü algoritmayı gizler; `BCryptPasswordHasher` maliyet 12 kullanır (testlerde 4). `PasswordPolicy` yeni şifreleri denetler (en az 8 karakter, harf ve rakam, en çok 72 bayt).
- `AuthServiceImpl`: yanlış kullanıcı adı ve yanlış şifre aynı mesajı verir; kullanıcı bulunamasa da sahte hash karşılaştırılır (zamanlama farkı sızdırmaz); pasif hesap bilgisi yalnızca şifre doğruysa söylenir.
- `Authorizer`: oturum yoksa `AuthenticationException`, rol yetersizse `AuthorizationException`. Kurallar servislerde uygulanır, arayüz yalnızca kolaylık sağlar.
- Roller: ADMIN (kullanıcı yönetimi dahil her şey), LIBRARIAN (üye, ödünç, iade), MEMBER (şimdilik servis işlemi yok).
- `UserServiceImpl`: son aktif yöneticiyi koruma ve kendini pasifleştirmeyi engelleme kuralları.
- `InitialAdminInitializer`: kullanıcı tablosu boşken `LIBRARY_ADMIN_PASSWORD` ile `admin` hesabını oluşturur; oturum gerektirmez, yalnızca açılışta çağrılır.

## Arayüz mimarisi (JavaFX)

- `App` açılışta `AppContext`'i kurar; `Navigator` ekranları FXML'den yükler ve controller'ları `(AppContext, Navigator)` yapıcısıyla üretir (statik durum yok).
- `MainController` kabuktur: sol kenar çubuğu (rol bazlı menü), üst başlık ve ekranların değiştiği içerik alanı. Ekranlar her seçimde yeniden yüklenir, böylece veri güncel kalır.
- Yavaş işler (veritabanı, BCrypt) `AsyncTasks` ile arka plan thread'inde çalışır; sonuç arayüz thread'ine döner.
- Hatalar `UiErrors` ile kullanıcıya anlaşılır metne çevrilir; beklenmeyen hatalarda ayrıntı gösterilmez.
- Görünüm `css/app.css` içinde tek temada toplanır (renkler `.root` değişkenleridir); durum rozetleri `BadgeCell` ile çizilir.
- Menü gizleme yalnızca kolaylıktır; asıl yetki denetimi servis katmanındadır.

## Test stratejisi

Birim testleri Mockito ile (`*Test`, Surefire); entegrasyon testleri Testcontainers ile gerçek PostgreSQL üzerinde (`*IT`, Failsafe), eşzamanlı ödünç senaryosu dahil.

## Bilinen sınırlar

- İki yöneticinin aynı anda birbirini pasifleştirmesi gibi nadir yarış durumları kilitlenmez.
- MEMBER rolü için "kendi kayıtlarım" okuma yolu yok; üye portalıyla gelecek.
- Oturum tek kullanıcılıdır (masaüstü uygulaması varsayımı).

## Saf (JavaFX'siz) arayüz mantığı

Birim testle doğrudan sınanabilmesi için arayüz mantığı JavaFX'ten ayrı sınıflarda tutulur:
`BookSearch`, `CategoryFilter`, `CategoryDistribution`, `FineCalculator`, `DueSoon`,
`MonthlyLoanCounts`, `CommandPaletteModel`, `ChatBotEngine`, `BookRecommender`, `TurkishCollation`,
`Initials`. Görünüm sınıfları (`ChatBotView`, `CommandPalette`, `*Controller`) yalnızca bu
mantığı çağırır ve ekrana yazar. `Control` alt sınıfları (ör. `BadgeCell`) araç takımı olmadan
yüklenemediği için eşleme mantığı `BadgeStyles` içinde tutulur.

## Yüzen bileşenler

Ana pencerenin kökü bir `StackPane`'dir: içerik, üst menü, sohbet asistanı (`ChatBotView`) ve komut
paleti (`CommandPalette`) aynı kökte üst üste durur; toast bildirimleri de aynı köke eklenir.

## Denetim izi

`V2__audit_trail_and_indexes.sql` ödünç, kitap ve üye tablolarına `AFTER` tetikleyicileri ekler;
değişiklikler `audit_logs` tablosuna düşer. Kayıt uygulama kodundan bağımsız, veritabanı
seviyesinde tutulur: hangi yoldan değişirse değişsin atlanmaz. Ödünç kayıtlarında `user_id`
işlemi yapan personeldir. Toplu veri yüklemesi (`DemoDataSeeder`) oturumda
`SET LOCAL library.audit = 'off'` vererek günlüğü susturur. Davranış `AuditTrailIT` ile gerçek
PostgreSQL üzerinde sınanır.

