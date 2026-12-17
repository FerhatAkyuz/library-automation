# Kullanım Kılavuzu

Bu kılavuz uygulamayı günlük kullanan kütüphaneciler ve üyeler içindir. Kurulum için
[README](../README.md) dosyasına bakın.

## Giriş

Kullanıcı adı ve şifrenizle giriş yapın. Şifre alanındaki **Göster** düğmesi yazdığınızı gösterir;
Caps Lock açıksa alanın altında uyarı çıkar. Üst üste 5 hatalı denemede giriş 5 dakika kilitlenir.
İlk girişten sonra sağ üstteki adınıza tıklayıp **Şifremi değiştir** ile şifrenizi yenileyin.

## Roller

| Rol | Yapabilecekleri |
|-----|-----------------|
| Yönetici | Her şey; kullanıcı hesaplarını yönetir |
| Kütüphaneci | Kitap, üye, ödünç/iade ve raporlar |
| Üye | Kataloğa bakar, kitap arar, öneri alır |

## Ekranlar

- **Ana Sayfa** (Ctrl+1): özet kartlar, kategori dağılımı, geciken ve yaklaşan iadeler. "Bana Kitap Öner" rastgele müsait bir kitabı açar.
- **Katalog** (Ctrl+2): yazdıkça arama (başlık, yazar, ISBN), kategori ve "Sadece müsait" süzgeci, Tablo / Kartlar görünümü. Satıra çift tıklayınca ayrıntılar açılır. Personel yeni kitap ekler, düzenler, nüsha ekler ve siler.
- **Ödünç / İade** (Ctrl+3, personel): üye numarası ve nüsha barkoduyla ödünç verilir. İade için kaydı seçip **İade Al**'a basın ya da **Barkodla hızlı iade** kutusuna barkodu yazıp Enter'a basın. **Süre Uzat (+7 gün)** bir ödünçte en çok 2 kez kullanılabilir.
- **Üyeler** (Ctrl+4, personel): üye ekleme, düzenleme, pasifleştirme ve **Ödünç Geçmişi**.
- **Raporlar** (Ctrl+6, personel): son 6 ayın ödünç grafiği, en aktif üyeler, en çok ödünç alınan kitaplar.
- **Kullanıcılar** (Ctrl+5, yönetici): hesap oluşturma ve rol atama.

## Gecikme cezası

Son teslim tarihi geçen her gün için 2,00 ₺ hesaplanır ve **Ceza** sütununda görünür. İade edilen kayıtlarda ceza gösterilmez.

## Kısayollar

| Kısayol | İş |
|---------|----|
| Ctrl+1 … Ctrl+6 | Ekranlar arasında geçiş |
| Ctrl+K | Komut paleti: ekran adı veya kitap adı yazıp Enter |
| Ctrl+F | Aramaya odaklan |
| F5 | Ekranı yenile |

## Kütüphane Asistanı

Sağ alttaki yuvarlak düğme sohbet asistanını açar. Menüden konu seçebilir ya da serbest yazabilirsiniz:
"Suç ve Ceza var mı?", "bilim kurgu öner", "kaç kitap var?", "iade nasıl yapılır?" gibi.
Asistan dış bir servise bağlanmaz; yanıtlar uygulamanın içindedir.

## Dışa aktarma

Katalog, Ödünç / İade ve Üyeler ekranlarındaki **CSV** düğmesi listeyi Excel'de doğrudan açılan
(noktalı virgül ayraçlı, UTF-8) bir dosyaya kaydeder.

## Denetim kaydı

Ödünç verme, iade, süre uzatma, kitap ve üye değişiklikleri veritabanında `audit_logs` tablosuna
otomatik yazılır. Ör. son 20 kayıt için:

```sql
SELECT created_at, action, entity_name, details
FROM audit_logs ORDER BY id DESC LIMIT 20;
```

## Sık karşılaşılan sorunlar

| Belirti | Çözüm |
|---------|-------|
| "Veritabanına bağlanılamadı" | Docker Desktop açık mı? `docker compose up -d postgres` ve `docker compose ps` (healthy) |
| Katalog boş | `.env` içinde `LIBRARY_SEED_DEMO=true` olmalı; uygulamayı yeniden başlatın |
| Giriş kilitlendi | 5 dakika bekleyin ya da yöneticiden yeni şifre isteyin |
