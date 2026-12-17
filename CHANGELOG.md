# Değişiklik Günlüğü

Biçim [Keep a Changelog](https://keepachangelog.com/tr/1.1.0/) esasına göredir.

## [Yayınlanmamış]

### Eklendi
- Veritabanı denetim izi (V2 migrasyonu): ödünç, kitap ve üye değişiklikleri tetikleyicilerle `audit_logs`'a yazılır; toplu örnek veri günlüğü şişirmez.
- Ek indeksler: `loans(copy_id)`, `loans(loan_date)`, `audit_logs(created_at)`.
- Tablo sütunlarında doğru sıralama (tarih, tutar, sayı, Türkçe metin).
- Asistan: komut paleti, kitap/üye yönetimi ve rapor/CSV konuları.
- `docs/user-guide.md` kullanım kılavuzu, `.gitattributes`.

## [0.8.0]

### Eklendi
- Komut paleti (Ctrl+K): ekran geçişi, tema, çıkış ve kitap arama.
- Ana sayfada "Yaklaşan iadeler" paneli; personel girişinde geciken iade bildirimi.
- Raporlar ekranına "En çok ödünç alınan kitaplar".
- Asistan: katalogda arama ("X var mı") ve canlı istatistik yanıtları.
- Depo: Dependabot, CodeQL, PR/issue şablonları, SECURITY.md, CONTRIBUTING.md, `scripts/start.ps1`.

### Değişti
- CI eylemleri güncel sürümlere yükseltildi.

## [0.7.0]

### Eklendi
- Raporlar ekranı (aylık ödünç grafiği, en aktif üyeler), "Bana Kitap Öner", Türkçe alfabeye uygun sıralama, toast bildirimleri.
- Kütüphane Asistanı (sohbet botu), hap biçimli üst menü ve avatar, buzlu cam tasarım.

## [0.6.0]

### Eklendi
- Kitap ayrıntı penceresi, kart görünümü, "sadece müsait" süzgeci, gecikme cezası, üye ödünç geçmişi, barkodla hızlı iade.
- Modern Klasikler serisi (93 eser, 183 baskı) ve demo veri yükleyici.
- Koyu tema, CSV dışa aktarma, klavye kısayolları, hareketsizlikte oturum kapatma.

## [0.1.0 – 0.5.0]

- İskelet, katmanlı mimari, PostgreSQL + Flyway, kimlik doğrulama ve yetkilendirme, JavaFX ekranları.
