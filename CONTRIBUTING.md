# Katkı Rehberi

## Geliştirme ortamı

1. JDK 21, Maven ve Docker Desktop kurulu olmalı.
2. `cp .env.example .env` ve içindeki şifreleri değiştir (`.env` asla commit edilmez).
3. `docker compose up -d` ile PostgreSQL'i başlat.
4. `mvn clean verify` ile derle ve tüm testleri çalıştır.
5. `mvn javafx:run` ile uygulamayı aç. Windows'ta `scripts/start.ps1` hepsini sırayla yapar.

## Kodlama kuralları

- Paket kökü `com.library`; `module-info` ve Lombok kullanılmaz.
- Katmanlar: `domain` → `repository` → `service` → `ui`. Üst katman alt katmanı bilir, tersi olmaz.
- Yetki denetimi servis katmanında yapılır (`Authorizer`).
- JavaFX'e bağlı olmayan mantık ayrı, saf sınıflara konur ve birim testle sınanır
  (`BookSearch`, `FineCalculator`, `ChatBotEngine` gibi).
- Genel (public) sınıf ve metotlara Javadoc yaz.
- Arayüz metinleri Türkçe, kod ve değişken adları İngilizcedir.

## Commit ve PR

- Küçük, tek amaçlı commit'ler; mesajın ilk satırı değişikliği özetler.
- PR açmadan önce `mvn clean verify` yeşil olmalı.
