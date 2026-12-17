package com.library.ui;

import java.util.List;
import java.util.Locale;

/**
 * Kütüphane asistanının konuşma mantığı: menüler, yanıtlar ve serbest yazıdan konuya yönlendirme.
 * Saf mantıktır (JavaFX'e bağlı değildir); bu yüzden birim testle sınanır. Ağ veya dış servis
 * kullanmaz; yanıtlar uygulamanın gerçek özelliklerine göre yazılmıştır.
 */
final class ChatBotEngine {

    /** Yanıtın ardından görünümün yapması gereken iş. */
    enum Action {
        /** Yalnızca mesaj ve seçenekler gösterilir. */
        NONE,
        /** {@link Reply#keywords()} ile eşleşen kitaplar bulunup gösterilir. */
        RECOMMEND,
        /** Katalog ekranı açılır. */
        OPEN_CATALOG,
        /** Güncel kütüphane sayıları (kitap, üye, ödünç, gecikme) getirilip yazılır. */
        STATS,
        /** {@link Reply#keywords()} içindeki ilk metin katalogda başlık/yazarda aranır. */
        SEARCH
    }

    /** Tıklanabilir seçenek: görünen metin ve gidilecek konu kimliği. */
    record Option(String label, String target) {
    }

    /**
     * Botun yanıtı.
     *
     * @param messages  art arda gösterilecek mesajlar
     * @param options   yanıtın altındaki seçenekler
     * @param action    görünümün ayrıca yapacağı iş
     * @param keywords  {@link Action#RECOMMEND} için kategori anahtar sözcükleri (boş = herhangi)
     */
    record Reply(List<String> messages, List<Option> options, Action action, List<String> keywords) {
    }

    private static final Locale TR = Locale.forLanguageTag("tr");

    private static final Option MENU = new Option("Ana menü", "menu");

    /** @return karşılama mesajı ve ana menü */
    Reply start() {
        return mainMenu("Merhaba! Ben Kütüphane Asistanı. Size nasıl yardımcı olabilirim?");
    }

    /**
     * @param target seçeneğin konu kimliği
     * @return o konunun yanıtı; bilinmeyen kimlik ana menüye döner
     */
    Reply select(String target) {
        return switch (target == null ? "" : target) {
            case "app" -> menu("Uygulamayla ilgili neyi öğrenmek istersiniz?",
                    new Option("Ekranlar ve roller", "app.screens"),
                    new Option("Kısayollar", "app.shortcuts"),
                    new Option("Arama ve filtreler", "app.search"),
                    new Option("Komut paleti", "app.palette"),
                    new Option("Kitap ve üye yönetimi", "app.manage"),
                    new Option("Raporlar ve CSV", "app.reports"),
                    new Option("Tema ve oturum", "app.theme"));
            case "app.screens" -> info(List.of(
                    "Üstteki menüden gezersiniz: Ana Sayfa, Katalog, Ödünç / İade, Üyeler, Raporlar, Kullanıcılar.",
                    "Ödünç / İade, Üyeler ve Raporlar yalnızca personele açıktır; Kullanıcılar ekranını sadece yönetici görür."),
                    "app");
            case "app.shortcuts" -> info(List.of(
                    "Ctrl+1 … Ctrl+6: ekranlar arasında geçiş. Ctrl+F: aramaya odaklan. F5: ekranı yenile."),
                    "app");
            case "app.search" -> info(List.of(
                    "Katalogda yazdıkça arama yapılır; başlık, yazar ve ISBN'de aranır. Kategori listesi ve \"Sadece müsait\" ile daraltabilir, Tablo / Kartlar düğmesiyle görünümü değiştirebilirsiniz.",
                    "Bir kitaba çift tıklarsanız ayrıntıları açılır. CSV düğmesi listeyi Excel'de açılabilir dosyaya aktarır."),
                    "app");
            case "app.theme" -> info(List.of(
                    "Sağ üstteki adınıza tıklayıp \"Koyu tema\"yı açabilirsiniz; seçiminiz hatırlanır.",
                    "15 dakika işlem yapmazsanız güvenliğiniz için oturum kapanır. Üst üste 5 hatalı şifre girişinde giriş 5 dakika kilitlenir."),
                    "app");

            case "app.palette" -> info(List.of(
                    "Ctrl+K ile komut paleti açılır. Bir ekranın adını yazıp Enter'a basarak oraya geçebilir, kitap adı ya da yazar yazarak kitabın ayrıntı penceresini açabilirsiniz. Esc kapatır."),
                    "app");
            case "app.manage" -> info(List.of(
                    "Katalog ekranında (personel) \"Yeni Kitap\", \"Düzenle\", \"Nüsha Ekle\" ve \"Sil\" düğmeleri bulunur; yeni bir kitaba nüsha eklemeden ödünç verilemez.",
                    "Üyeler ekranında \"+ Yeni Üye\", \"Düzenle\", \"Pasifleştir\" ve üyenin geçmişini gösteren \"Ödünç Geçmişi\" vardır."),
                    "app");
            case "app.reports" -> info(List.of(
                    "Raporlar ekranı son 6 ayın ödünç grafiğini, en aktif üyeleri ve en çok ödünç alınan kitapları gösterir (Ctrl+6, personel).",
                    "Katalog, Ödünç / İade ve Üyeler ekranlarındaki CSV düğmesi listeyi Excel'de açılabilir bir dosyaya kaydeder."),
                    "app");

            case "loans" -> menu("İade ve ödünç işlemlerinde hangi konuda yardım istersiniz?",
                    new Option("Ödünç verme", "loans.borrow"),
                    new Option("İade alma", "loans.return"),
                    new Option("Süre uzatma", "loans.renew"),
                    new Option("Gecikme cezası", "loans.fine"));
            case "loans.borrow" -> info(List.of(
                    "Ödünç / İade ekranında \"Yeni ödünç işlemi\" bölümüne üye numarasını ve nüsha barkodunu yazın, son teslim tarihini seçin ve \"Ödünç Ver\"e basın.",
                    "Pasif üyeye veya rafta olmayan nüshaya ödünç verilemez."),
                    "loans");
            case "loans.return" -> info(List.of(
                    "Listeden kaydı seçip \"İade Al\"a basabilirsiniz. Daha hızlısı: \"Barkodla hızlı iade\" kutusuna kitabın barkodunu yazıp Enter'a basın."),
                    "loans");
            case "loans.renew" -> info(List.of(
                    "Kaydı seçip \"Süre Uzat (+7 gün)\" düğmesine basın. Bir ödünç en fazla 2 kez uzatılabilir.",
                    "Gecikmiş veya iade edilmiş kayıtlar uzatılamaz."),
                    "loans");
            case "loans.fine" -> info(List.of(
                    "Gecikme cezası, gecikilen gün sayısı × 2,00 ₺ olarak hesaplanır ve tabloda \"Ceza\" sütununda görünür.",
                    "İade edilen kayıtlarda ceza gösterilmez."),
                    "loans");

            case "rec" -> menu("Hangi türde bir kitap istersiniz?",
                    new Option("Drama / Tiyatro", "rec.drama"),
                    new Option("Bilim Kurgu", "rec.scifi"),
                    new Option("Polisiye", "rec.crime"),
                    new Option("Tarih", "rec.history"),
                    new Option("Felsefe", "rec.philosophy"),
                    new Option("Rus Edebiyatı", "rec.russian"),
                    new Option("Fransız Edebiyatı", "rec.french"),
                    new Option("Modern Klasikler", "rec.modern"),
                    new Option("Türk Edebiyatı", "rec.turkish"),
                    new Option("Beni şaşırt", "rec.any"));
            case "rec.drama" -> recommend("Drama için tiyatro ve dünya klasiklerine bakıyorum…", "rec.drama", "tiyatro", "dünya klasikleri");
            case "rec.scifi" -> recommend("Bilim kurgu raflarına bakıyorum…", "rec.scifi", "bilim kurgu");
            case "rec.crime" -> recommend("Polisiye ve gerilim raflarına bakıyorum…", "rec.crime", "polisiye");
            case "rec.history" -> recommend("Tarih raflarına bakıyorum…", "rec.history", "tarih");
            case "rec.philosophy" -> recommend("Felsefe raflarına bakıyorum…", "rec.philosophy", "felsefe");
            case "rec.russian" -> recommend("Rus edebiyatından seçiyorum…", "rec.russian", "rus edebiyatı");
            case "rec.french" -> recommend("Fransız edebiyatından seçiyorum…", "rec.french", "fransız edebiyatı");
            case "rec.modern" -> recommend("Modern Klasikler serisinden seçiyorum…", "rec.modern", "modern klasikler");
            case "rec.turkish" -> recommend("Türk edebiyatından seçiyorum…", "rec.turkish", "türk edebiyatı");
            case "rec.any" -> recommend("Rastgele güzel şeyler seçiyorum…", "rec.any");

            case "account" -> menu("Hesap ve güvenlik hakkında ne öğrenmek istersiniz?",
                    new Option("Şifremi değiştirmek", "account.password"),
                    new Option("Giriş kilitlendi", "account.lock"),
                    new Option("Rollerin yetkileri", "account.roles"));
            case "account.password" -> info(List.of(
                    "Sağ üstteki adınıza tıklayın, \"Şifremi değiştir\"i seçin; mevcut şifrenizi ve yeni şifrenizi girin."),
                    "account");
            case "account.lock" -> info(List.of(
                    "Üst üste 5 hatalı şifre girilirse hesap güvenlik için yaklaşık 5 dakika kilitlenir. Süre dolunca tekrar deneyebilirsiniz.",
                    "Şifrenizi hatırlamıyorsanız yöneticinizden yeni şifre isteyin."),
                    "account");
            case "account.roles" -> info(List.of(
                    "Yönetici: her şeyi yapar, kullanıcıları yönetir. Kütüphaneci: kitap, üye ve ödünç işlemleri. Üye: kataloğa bakar ve kitap arar."),
                    "account");

            case "act.catalog" -> new Reply(List.of("Kataloğu açıyorum."), List.of(MENU), Action.OPEN_CATALOG, List.of());
            default -> mainMenu("Ana menüdesiniz. Ne yapmak istersiniz?");
        };
    }

    /**
     * Kullanıcının serbest yazdığı metni bir konuya yönlendirir.
     *
     * @param text yazılan metin
     * @return ilgili yanıt; anlaşılmazsa yardım menüsü
     */
    Reply ask(String text) {
        String t = text == null ? "" : text.toLowerCase(TR).strip();
        if (t.isEmpty()) {
            return start();
        }
        if (hasAny(t, "merhaba", "selam", "günaydın", "iyi akşamlar")) {
            return start();
        }
        if (hasAny(t, "teşekkür", "sağ ol", "sagol")) {
            return info(List.of("Rica ederim! Başka bir konuda yardımcı olabilir miyim?"), "menu");
        }
        if (hasAny(t, "kaç kitap", "kaç üye", "kaç nüsha", "kaç ödünç", "kaç iade", "kaç gecik", "gecikmiş kaç",
                "kaç tane", "istatistik", "özet", "durum nedir")) {
            return new Reply(List.of("Güncel durumu getiriyorum…"),
                    List.of(new Option("Kataloğu aç", "act.catalog"), MENU), Action.STATS, List.of());
        }
        if (hasAny(t, "bilim kurgu", "scifi", "uzay")) {
            return select("rec.scifi");
        }
        if (hasAny(t, "dram", "tiyatro")) {
            return select("rec.drama");
        }
        if (hasAny(t, "polisiye", "gerilim", "dedektif", "cinayet")) {
            return select("rec.crime");
        }
        if (hasAny(t, "tarih")) {
            return select("rec.history");
        }
        if (hasAny(t, "felsefe", "filozof")) {
            return select("rec.philosophy");
        }
        if (hasAny(t, "rus ")) {
            return select("rec.russian");
        }
        if (hasAny(t, "fransız")) {
            return select("rec.french");
        }
        if (hasAny(t, "modern klasik")) {
            return select("rec.modern");
        }
        if (hasAny(t, "türk edebiyat")) {
            return select("rec.turkish");
        }
        String term = searchTerm(t);
        if (term != null) {
            return new Reply(List.of("\"" + term + "\" için katalogda arıyorum…"),
                    List.of(new Option("Kataloğu aç", "act.catalog"), MENU), Action.SEARCH, List.of(term));
        }
        if (hasAny(t, "öner", "oku", "tavsiye")) {
            return select("rec");
        }
        if (hasAny(t, "ceza", "gecik")) {
            return select("loans.fine");
        }
        if (hasAny(t, "iade")) {
            return select("loans.return");
        }
        if (hasAny(t, "uzat")) {
            return select("loans.renew");
        }
        if (hasAny(t, "ödünç", "odunc")) {
            return select("loans.borrow");
        }
        if (hasAny(t, "şifre", "sifre", "parola")) {
            return select("account.password");
        }
        if (hasAny(t, "kilit", "giriş yapam")) {
            return select("account.lock");
        }
        if (hasAny(t, "rol", "yetki")) {
            return select("account.roles");
        }
        if (hasAny(t, "palet", "ctrl+k", "ctrl k")) {
            return select("app.palette");
        }
        if (hasAny(t, "yeni kitap", "kitap ekle", "nüsha ekle", "yeni üye", "üye ekle", "kitap sil", "pasifleştir")) {
            return select("app.manage");
        }
        if (hasAny(t, "rapor", "csv", "excel", "dışa aktar")) {
            return select("app.reports");
        }
        if (hasAny(t, "kısayol", "kisayol")) {
            return select("app.shortcuts");
        }
        if (hasAny(t, "tema", "koyu")) {
            return select("app.theme");
        }
        if (hasAny(t, "ara ", "arama", "filtre", "katalog")) {
            return select("app.search");
        }
        if (hasAny(t, "uygulama", "ekran", "menü", "nasıl")) {
            return select("app");
        }
        return mainMenu("Bunu tam anlayamadım. Aşağıdaki konulardan birini seçebilir veya farklı sözcüklerle yazabilirsiniz.");
    }

    /**
     * "X kitabı var mı", "X var mı", "ara X", "bul X" veya "X ara" biçimli cümlelerden aranan metni çıkarır.
     *
     * @param text küçük harfe çevrilmiş cümle
     * @return aranan metin; cümle bir arama değilse {@code null}
     */
    static String searchTerm(String text) {
        String t = text.strip().replaceAll("[?!.]+$", "").strip();
        java.util.regex.Matcher exists = java.util.regex.Pattern
                .compile("^(.+?)\\s+(?:kitab[ıi]\\s+|romanı\\s+|eseri\\s+)?var\\s*m[ıi]$").matcher(t);
        if (exists.matches()) {
            return clean(exists.group(1));
        }
        java.util.regex.Matcher prefix = java.util.regex.Pattern
                .compile("^(?:ara|bul|arıyorum|aratır mısın)\\s+(.+)$").matcher(t);
        if (prefix.matches()) {
            return clean(prefix.group(1));
        }
        java.util.regex.Matcher suffix = java.util.regex.Pattern.compile("^(.+?)\\s+(?:ara|bul)$").matcher(t);
        if (suffix.matches()) {
            return clean(suffix.group(1));
        }
        return null;
    }

    private static String clean(String raw) {
        String term = raw.replaceAll("\\s+(kitabını|kitabı|kitap|romanını|romanı)$", "").strip();
        return term.isEmpty() || term.length() < 2 ? null : term;
    }

    private static boolean hasAny(String text, String... needles) {
        String padded = text + " ";
        for (String needle : needles) {
            if (padded.contains(needle)) {
                return true;
            }
        }
        return false;
    }

    private static Reply mainMenu(String greeting) {
        return menu(greeting,
                new Option("Uygulama ile ilgili", "app"),
                new Option("İade ve ödünç işlemleri", "loans"),
                new Option("Kitap önerisi", "rec"),
                new Option("Hesap ve güvenlik", "account"));
    }

    private static Reply menu(String message, Option... options) {
        return new Reply(List.of(message), List.of(options), Action.NONE, List.of());
    }

    private static Reply info(List<String> messages, String backTarget) {
        String backLabel = "menu".equals(backTarget) ? "Ana menü" : "Başka soru";
        return new Reply(messages, List.of(new Option(backLabel, backTarget), MENU), Action.NONE, List.of());
    }

    private static Reply recommend(String message, String again, String... keywords) {
        return new Reply(List.of(message),
                List.of(new Option("Başka öner", again), new Option("Tür değiştir", "rec"),
                        new Option("Kataloğu aç", "act.catalog"), MENU),
                Action.RECOMMEND, List.of(keywords));
    }
}
