# ADR-0001: Tüm entity tablolarında `created_at` / `updated_at`

- **Durum:** Kabul edildi
- **Tarih:** 2026-12-03

## Bağlam

Tüm entity'ler `BaseEntity`'den türer ve `createdAt` / `updatedAt` alanlarını taşır. Mimari
raporundaki ilk şema taslağında `publishers`, `authors` ve `categories` tablolarında bu
sütunlar yoktu. Bu üç tablo için iki alan her zaman `null` kalacaktı.

## Karar

`publishers`, `authors` ve `categories` tablolarına şu sütunlar eklenir:

```
created_at TIMESTAMP NOT NULL DEFAULT NOW()
updated_at TIMESTAMP NOT NULL DEFAULT NOW()
```

Böylece `BaseEntity` ile **tüm** entity tabloları tutarlı olur. Kapsam dışı kalan
`book_authors` ve `book_categories` ara tablolarında bu sütunlar yoktur; bunlar entity değil,
ilişki tablolarıdır.

## Uygulama notları (V1__init.sql yazılırken)

- `DEFAULT NOW()` yalnızca **INSERT** anında çalışır. `updated_at` değerinin UPDATE'te de
  güncellenmesi için ya bir `BEFORE UPDATE` tetikleyicisi (trigger) tanımlanır ya da repository
  katmanı UPDATE sorgusunda `updated_at = NOW()` yazar. Varsayılan tercih: **trigger**
  (uygulama dışından yapılan güncellemelerde de doğru kalır).
- Mimari raporundaki SQL taslağı bu karardan önce yazılmıştır; geçerli kaynak
  `src/main/resources/db/migration/` altındaki Flyway dosyalarıdır.

## Sonuçlar

- (+) Tüm varlıklarda aynı denetim alanları, `RowMapper` kodunda istisna yok.
- (+) Verinin ne zaman eklendiği/değiştiği izlenebilir.
- (-) Üç tabloda küçük bir ek depolama maliyeti (ihmal edilebilir).

## Güncelleme (Adım 7): kapsamın netleştirilmesi

İlk karar yalnızca `publishers`, `authors` ve `categories` tablolarını ele alıyordu. `V1__init.sql`
yazılırken görüldü ki `BookCopy`, `Loan`, `Reservation` ve `Fine` de `BaseEntity`'den türüyor ve
şema taslağında `updated_at` (bazılarında `created_at`) yoktu. Aynı gerekçeyle (entity ile tablo
tutarlılığı) kural şöyle genişletildi:

- **`created_at` + `updated_at` taşıyan tablolar (10):** `users`, `members`, `publishers`, `authors`,
  `categories`, `books`, `book_copies`, `loans`, `reservations`, `fines`. Hepsinde `updated_at`,
  `set_updated_at()` tetikleyicisiyle her UPDATE'te güncellenir.
- **Ekleme-yalnızca (append-only) tablolar:** `payments` (`paid_at`), `notifications` ve
  `audit_logs` (`created_at`). Bu kayıtlar güncellenmez, `updated_at` taşımazlar.
- **İlişki tabloları:** `book_authors`, `book_categories` zaman damgası taşımaz.

`SchemaScriptTest` bu kuralı otomatik doğrular.
