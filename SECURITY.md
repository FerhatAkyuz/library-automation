# Güvenlik Politikası

## Güvenlik açığı bildirme

Bir güvenlik açığı bulduysanız lütfen herkese açık bir issue açmayın. Bunun yerine GitHub'daki
**Security → Report a vulnerability** bölümünden özel bildirim gönderin.

## Projedeki güvenlik önlemleri

- Şifreler BCrypt ile saklanır; düz metin şifre hiçbir yerde tutulmaz.
- Üst üste 5 hatalı girişte hesap 5 dakika kilitlenir.
- Yetki denetimi arayüzde değil, servis katmanında yapılır.
- `.env` dosyası Git'e eklenmez; örnek değerler `.env.example` içindedir.
- Başlangıç yönetici şifresi migrasyona gömülmez, `LIBRARY_ADMIN_PASSWORD` ile verilir.
- 15 dakika hareketsizlikte oturum kapanır.
