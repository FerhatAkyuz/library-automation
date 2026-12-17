# Library Automation

Java 21 ile yazılmış, katmanlı ve test odaklı bir kütüphane otomasyonu. Nesne yönelimli programlama dersi projesi olarak başladı; mimari ve test kalitesi portföy ve mülakat düzeyinde tutuluyor.

![CI](https://github.com/FerhatAkyuz/library-automation/actions/workflows/ci.yml/badge.svg)

## Durum

| Faz | Kapsam | Durum |
|-----|--------|-------|
| 0 | İskelet, Maven, Docker Compose, yapılandırma | Tamam |
| 1 | Domain, repository, servis ve testler | Tamam |
| 2 | Kullanıcı, kimlik doğrulama (BCrypt), yetkilendirme | Tamam |
| 3 | JavaFX arayüzü: giriş, ana sayfa, katalog, üyeler, ödünç/iade, kullanıcı yönetimi | Tamam |
| 4 | Raporlar, dışa aktarma, komut paleti, asistan, ek özellikler | Tamam |

## Öne çıkan özellikler

- Rol bazlı arayüz (yönetici, kütüphaneci, üye) ve servis katmanında yetki denetimi
- Hatalı girişlerde geçici kilit (5 deneme / 5 dakika), BCrypt şifreleme, şifre göster/gizle ve Caps Lock uyarısı
- Anlık katalog araması (başlık, yazar, ISBN) ve kategori süzgeci; CSV dışa aktarma
- Ana sayfa: istatistik kartları, kategori dağılımı, geciken iadeler
- Koyu tema, pencere boyutunu hatırlama, klavye kısayolları (Ctrl+1..6, Ctrl+K komut paleti, Ctrl+F, F5)
- 15 dakika hareketsizlikte otomatik oturum kapatma
- Veritabanı tetikleyicileriyle otomatik denetim kaydı (ödünç, kitap ve üye değişiklikleri `audit_logs` tablosunda)

Ayrıntılı kullanım için [Kullanım Kılavuzu](docs/user-guide.md).

## Hızlı başlangıç (Windows)

```
copy .env.example .env      # şifreleri düzenle, LIBRARY_SEED_DEMO=true ile demo kitapları yüklenir
.\scripts\start.ps1         # Docker'ı kontrol eder, PostgreSQL'i başlatır, uygulamayı açar
```

Elle: `docker compose up -d`, ardından `mvn clean verify` ve `mvn javafx:run`.

## Teknoloji

Java 21, Maven, PostgreSQL 16, JDBC + HikariCP, Flyway, JUnit 5, Mockito, AssertJ, Testcontainers, JaCoCo, GitHub Actions.

## Mimari

```
com.library
├── domain      model, enums, exception, policy (saf Java, altyapıdan bağımsız)
├── repository  arayüzler + jdbc/ uygulamaları (Template Method: AbstractJdbcRepository)
├── service     iş kuralları, impl/ uygulamaları
├── config      AppProperties, DatabaseConfig, ConnectionPool, DatabaseMigrator
└── util        yardımcı sınıflar
```

Öne çıkan tasarım kararları:

- **Transaction yönetimi:** `TransactionManager` ile thread'e bağlı bağlantı; iç içe çağrılar dıştaki transaction'a katılır, `RuntimeException` ve `Error` durumunda geri alınır.
- **Eşzamanlılık:** Ödünç verirken nüsha `SELECT ... FOR UPDATE` ile kilitlenir; ek olarak veritabanında kısmi benzersiz indeks (`uq_active_loan_per_copy`) güvence sağlar. Eşzamanlı ödünç senaryosu entegrasyon testiyle doğrulanır.
- **Durum makinesi:** `BookCopy` geçişleri (AVAILABLE, LOANED, RESERVED, LOST, DAMAGED) entity içinde korunur.
- **Zaman:** Servisler `java.time.Clock` alır; testler sabit saatle çalışır.
- **Güvenlik:** Şifreler BCrypt ile hash'lenir (düz şifre hiçbir yerde saklanmaz). Giriş hatası kullanıcı adının varlığını belli etmez. Yetki, rol bazlı olarak **servis katmanında** denetlenir (`Authorizer`); işlemi yapan kişi (`processedBy`) çağıranın verdiği değer değil, oturumdaki kullanıcıdır. Son aktif yönetici silinemez veya pasifleştirilemez.
- **İlk yönetici:** Şifre migration'a gömülmez; sistemde hiç kullanıcı yokken `LIBRARY_ADMIN_PASSWORD` ortam değişkeninden oluşturulur.
- **Şema:** Flyway (`V1__init.sql`), PostgreSQL native enum'ları, `updated_at` tetikleyicisi. Gerekçeler `docs/adr` altında.
- **Yapılandırma önceliği:** ortam değişkeni (`LIBRARY_` öneki) > `-D` > `.env` > `application.properties`.

Ayrıntılar: [docs/architecture.md](docs/architecture.md)

## Çalıştırma

Gereksinimler: JDK 21, Maven 3.9+, Docker.

```powershell
copy .env.example .env        # değerleri düzenleyin; .env repoya girmez
docker compose up -d          # PostgreSQL
mvn clean verify              # birim (Surefire) + entegrasyon (Failsafe, Testcontainers) testleri
```

Uygulamayı başlatmak için (ilk açılışta yönetici şifresi `.env` içindeki `LIBRARY_ADMIN_PASSWORD` değerinden gelir):

```powershell
mvn javafx:run
```

İlk girişten sonra sağ üstteki kullanıcı menüsünden **Şifremi değiştir** ile şifrenizi güncelleyin.

Örnek veri (gösterim için): `.env` dosyasına `LIBRARY_SEED_DEMO=true` ekleyin. Kitap tablosu **boşsa** uygulama ilk açılışta 17 kategoride ~1300 baskı, ~4600 nüsha, 64 üye ve 140 ödünç kaydı yükler (başlıklar ve yazarlar gerçek; ISBN, yayınevi, üye ve ödünçler uydurmadır). Sıfırdan başlamak için: `docker compose down -v` ardından `docker compose up -d`. Veriyi yeniden üretmek için: `python tools/generate_demo_data.py`.

Kapsam raporu: `target/site/jacoco/index.html`

## Testler

- `*Test`: birim testleri (Mockito), Surefire
- `*IT`: PostgreSQL konteynerinde entegrasyon testleri, Failsafe. Docker yoksa atlanır.

## Lisans

Eğitim ve portföy amaçlıdır.

## Ek özellikler (v0.7.0)

- **Modern Klasikler** serisi (93 eser, 183 baskı) demo verisine eklenir; kategori yoksa açılışta otomatik yüklenir.
- Katalogda **kart görünümü**, "sadece müsait" filtresi ve kitap ayrıntı penceresi.
- Gecikme **ceza** hesabı, üye **ödünç geçmişi**, **barkodla hızlı iade**.
- **Raporlar** ekranı (aylık ödünç grafiği, en aktif üyeler; Ctrl+6).
- Panoda **"Bana Kitap Öner"** düğmesi, Türkçe alfabeye uygun **sıralama** ve bildirim (toast) mesajları.
- Sağ altta **Kütüphane Asistanı** (sohbet botu): uygulama, iade/ödünç, hesap konularında yardım ve katalogdan tür bazlı kitap önerisi (dış servis kullanmaz).
