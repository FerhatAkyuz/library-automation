# ADR-0002: Denetim izi veritabanı tetikleyicileriyle tutulur

- **Durum:** Kabul edildi
- **Tarih:** 2026-12-17

## Bağlam

`audit_logs` tablosu V1 şemasında vardı ama hiçbir yerde yazılmıyordu. "Bu kitabı kim sildi?",
"bu ödünç ne zaman uzatıldı?" sorularına cevap verilemiyordu. Denetim kaydını Java servislerinde
elle yazmak her yeni yolda unutulabilir; servis katmanı dışından (SQL betiği, yönetim aracı)
yapılan değişiklikler de kaçardı.

## Karar

Ödünç (`loans`), kitap (`books`) ve üye (`members`) tabloları için `AFTER` tetikleyicileri
`audit_logs`'a yazar (`V2__audit_trail_and_indexes.sql`):

- Ödünç: `LOAN_CREATED`, `LOAN_RENEWED`, `LOAN_RETURNED`, `LOAN_STATUS_CHANGED` (`user_id` = işlemi yapan personel)
- Kitap: `BOOK_CREATED`, `BOOK_UPDATED` (yalnızca başlık, ISBN, yayınevi, yıl değişirse), `BOOK_DELETED`
- Üye: `MEMBER_CREATED`, `MEMBER_UPDATED`, `MEMBER_ACTIVATED`, `MEMBER_DEACTIVATED`

Toplu örnek veri yüklemesi günlüğü doldurmasın diye oturum değişkeni `library.audit = 'off'`
tetikleyicileri atlatır. `audit_logs.user_id` yabancı anahtarı `ON DELETE SET NULL` yapılır; kullanıcı
silinse de kayıt kalır.

## Sonuçlar

- (+) Kayıt uygulama kodundan bağımsız; hiçbir yol atlanamaz.
- (+) Servis katmanı ve testleri değişmez.
- (−) Kitap ve üye kayıtlarında işlemi yapan kullanıcı bilinmez (`user_id` boş); bunun için
  uygulamanın her bağlantıda oturum değişkeni ayarlaması gerekir. İleride `SET LOCAL library.user_id`
  ile eklenebilir.
- (−) Her yazma küçük bir ek maliyet getirir; indeksler (`audit_logs(created_at)`) okumayı hızlı tutar.
