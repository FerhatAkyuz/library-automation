package com.library.domain.model;

import com.library.domain.exception.ValidationException;
import com.library.util.Validation;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

/**
 * Kitap (eser) bilgisi. Fiziksel kopyalar {@code BookCopy} sınıfında tutulur; bu sınıf
 * "Suç ve Ceza" gibi eserin kendisini temsil eder, rafta duran tek bir cildi değil.
 *
 * <p><b>İlişkiler:</b></p>
 * <ul>
 *   <li>{@link Publisher}: çoktan bire, isteğe bağlı referans.</li>
 *   <li>{@link Author}: çoktan çoğa, {@code List} olarak tutulur.</li>
 *   <li>{@link Category}: çoktan çoğa, {@code List} olarak tutulur.</li>
 * </ul>
 *
 * <p><b>Doğrulama kuralları:</b></p>
 * <ul>
 *   <li>Başlık zorunlu, en fazla {@value #TITLE_MAX_LENGTH} karakter.</li>
 *   <li>ISBN isteğe bağlı; girilirse 10 veya 13 haneli ve sağlama toplamı (checksum) geçerli
 *       olmalıdır. Tire ve boşluklar atılarak saklanır ({@code 978-0-306-40615-7} ->
 *       {@code 9780306406157}).</li>
 *   <li>Yayın yılı 1000-2100 arasında, sayfa sayısı pozitif olmalıdır.</li>
 * </ul>
 *
 * <p><b>Kapsam notu:</b> "Her kitabın en az bir yazarı olmalı" gibi kayıt zamanı kuralları bu
 * sınıfta değil {@code BookService}'te uygulanır; çünkü entity, veritabanından yarım dolu
 * halde de kurulabilmelidir (ör. önce kitap, sonra yazarları yüklenir).</p>
 *
 * <p><b>equals / hashCode:</b> {@link BaseEntity}'den miras alınır (kimliğe dayalı). ISBN doğal
 * bir anahtar gibi görünse de isteğe bağlıdır (eski kitaplarda yoktur) ve düzeltilebilir, bu
 * yüzden eşitlikte kullanılmaz.</p>
 */
public final class Book extends BaseEntity {

    /** Başlık için izin verilen en fazla uzunluk ({@code books.title VARCHAR(255)}). */
    public static final int TITLE_MAX_LENGTH = 255;

    /** Dil alanı için izin verilen en fazla uzunluk ({@code books.language VARCHAR(30)}). */
    public static final int LANGUAGE_MAX_LENGTH = 30;

    /** Kabul edilen en küçük yayın yılı (veritabanı CHECK kuralıyla aynı). */
    public static final int MIN_PUBLISH_YEAR = 1000;

    /** Kabul edilen en büyük yayın yılı (veritabanı CHECK kuralıyla aynı). */
    public static final int MAX_PUBLISH_YEAR = 2100;

    private String isbn;
    private String title;
    private Publisher publisher;
    private Integer publishYear;
    private String language;
    private Integer pageCount;
    private String description;

    private final List<Author> authors = new ArrayList<>();
    private final List<Category> categories = new ArrayList<>();

    /**
     * Boş kitap oluşturur. Veritabanı satırından nesne üretirken (RowMapper) kullanılır;
     * ardından alanlar setter'larla doldurulur.
     */
    public Book() {
        super();
    }

    /**
     * Zorunlu alanlarla yeni bir kitap oluşturur.
     *
     * @param title kitap başlığı
     * @throws ValidationException başlık boş veya çok uzunsa
     */
    public Book(String title) {
        super();
        setTitle(title);
    }

    /**
     * ISBN ve başlıkla yeni bir kitap oluşturur.
     *
     * @param isbn  ISBN-10 veya ISBN-13 (boş bırakılabilir)
     * @param title kitap başlığı
     * @throws ValidationException ISBN geçersizse veya başlık boş/çok uzunsa
     */
    public Book(String isbn, String title) {
        super();
        setIsbn(isbn);
        setTitle(title);
    }

    // ------------------------------------------------------------------
    // Basit alanlar
    // ------------------------------------------------------------------

    /**
     * @return tire ve boşluksuz ISBN; girilmemişse {@code null}
     */
    public String getIsbn() {
        return isbn;
    }

    /**
     * ISBN'i doğrular ve normalleştirir (tire/boşluk atılır, harfler büyütülür).
     *
     * @param isbn ISBN-10 veya ISBN-13; boş veya {@code null} ise ISBN temizlenir
     * @throws ValidationException uzunluk veya sağlama toplamı geçersizse
     */
    public void setIsbn(String isbn) {
        this.isbn = normalizeAndValidateIsbn(isbn);
    }

    /**
     * @return kitap başlığı
     */
    public String getTitle() {
        return title;
    }

    /**
     * @param title kitap başlığı (boşlukları kırpılarak saklanır)
     * @throws ValidationException başlık boş veya çok uzunsa
     */
    public void setTitle(String title) {
        this.title = Validation.requireText(title, "Kitap başlığı", TITLE_MAX_LENGTH);
    }

    /**
     * @return yayınevi; belirtilmemişse {@code null}
     */
    public Publisher getPublisher() {
        return publisher;
    }

    /**
     * @param publisher yayınevi; {@code null} verilerek yayınevi kaldırılabilir
     */
    public void setPublisher(Publisher publisher) {
        this.publisher = publisher;
    }

    /**
     * @return yayın yılı; belirtilmemişse {@code null}
     */
    public Integer getPublishYear() {
        return publishYear;
    }

    /**
     * @param publishYear yayın yılı ({@value #MIN_PUBLISH_YEAR}-{@value #MAX_PUBLISH_YEAR}) veya
     *                    {@code null}
     * @throws ValidationException yıl aralığın dışındaysa
     */
    public void setPublishYear(Integer publishYear) {
        this.publishYear = Validation.optionalInRange(
                publishYear, "Yayın yılı", MIN_PUBLISH_YEAR, MAX_PUBLISH_YEAR);
    }

    /**
     * @return kitabın dili; belirtilmemişse {@code null}
     */
    public String getLanguage() {
        return language;
    }

    /**
     * @param language kitabın dili; boş girilirse {@code null} saklanır
     * @throws ValidationException metin çok uzunsa
     */
    public void setLanguage(String language) {
        this.language = Validation.optionalText(language, "Dil", LANGUAGE_MAX_LENGTH);
    }

    /**
     * @return sayfa sayısı; belirtilmemişse {@code null}
     */
    public Integer getPageCount() {
        return pageCount;
    }

    /**
     * @param pageCount sayfa sayısı (en az 1) veya {@code null}
     * @throws ValidationException sayı pozitif değilse
     */
    public void setPageCount(Integer pageCount) {
        if (pageCount != null && pageCount < 1) {
            throw new ValidationException("Sayfa sayısı", "Sayfa sayısı pozitif olmalıdır: " + pageCount);
        }
        this.pageCount = pageCount;
    }

    /**
     * @return açıklama / özet; girilmemişse {@code null}
     */
    public String getDescription() {
        return description;
    }

    /**
     * @param description açıklama; boş girilirse {@code null} saklanır
     */
    public void setDescription(String description) {
        this.description = Validation.optionalText(description, "Açıklama", Integer.MAX_VALUE);
    }

    // ------------------------------------------------------------------
    // Yazarlar (çoktan çoğa)
    // ------------------------------------------------------------------

    /**
     * Kitabın yazarlarını <b>değiştirilemez</b> bir görünüm olarak verir. Listeyi değiştirmek için
     * {@link #addAuthor(Author)}, {@link #removeAuthor(Author)} veya {@link #setAuthors(Collection)}
     * kullanılmalıdır; böylece liste, sınıfın kontrolü dışında bozulamaz (kapsülleme).
     *
     * @return yazarların salt okunur listesi
     */
    public List<Author> getAuthors() {
        return Collections.unmodifiableList(authors);
    }

    /**
     * Kitaba yazar ekler. Aynı yazar zaten listedeyse işlem yapılmaz.
     *
     * @param author eklenecek yazar
     * @throws NullPointerException yazar {@code null} ise
     */
    public void addAuthor(Author author) {
        Objects.requireNonNull(author, "Yazar boş olamaz.");
        if (!authors.contains(author)) {
            authors.add(author);
        }
    }

    /**
     * Kitaptan yazar çıkarır.
     *
     * @param author çıkarılacak yazar
     * @return yazar listede varsa ve çıkarıldıysa {@code true}
     */
    public boolean removeAuthor(Author author) {
        return authors.remove(author);
    }

    /**
     * Yazar listesini verilen yazarlarla değiştirir. Tekrarlayan yazarlar bir kez alınır.
     * Repository katmanı, veritabanından okuduğu yazarları nesneye yüklerken bunu kullanır.
     *
     * @param newAuthors yeni yazarlar
     * @throws NullPointerException koleksiyon veya içindeki bir yazar {@code null} ise
     */
    public void setAuthors(Collection<Author> newAuthors) {
        Objects.requireNonNull(newAuthors, "Yazar listesi boş olamaz.");
        List<Author> copy = new ArrayList<>(newAuthors);
        authors.clear();
        copy.forEach(this::addAuthor);
    }

    // ------------------------------------------------------------------
    // Kategoriler (çoktan çoğa)
    // ------------------------------------------------------------------

    /**
     * Kitabın kategorilerini <b>değiştirilemez</b> bir görünüm olarak verir.
     *
     * @return kategorilerin salt okunur listesi
     * @see #getAuthors()
     */
    public List<Category> getCategories() {
        return Collections.unmodifiableList(categories);
    }

    /**
     * Kitaba kategori ekler. Aynı kategori zaten listedeyse işlem yapılmaz.
     *
     * @param category eklenecek kategori
     * @throws NullPointerException kategori {@code null} ise
     */
    public void addCategory(Category category) {
        Objects.requireNonNull(category, "Kategori boş olamaz.");
        if (!categories.contains(category)) {
            categories.add(category);
        }
    }

    /**
     * Kitaptan kategori çıkarır.
     *
     * @param category çıkarılacak kategori
     * @return kategori listede varsa ve çıkarıldıysa {@code true}
     */
    public boolean removeCategory(Category category) {
        return categories.remove(category);
    }

    /**
     * Kategori listesini verilen kategorilerle değiştirir. Tekrarlayanlar bir kez alınır.
     *
     * @param newCategories yeni kategoriler
     * @throws NullPointerException koleksiyon veya içindeki bir kategori {@code null} ise
     */
    public void setCategories(Collection<Category> newCategories) {
        Objects.requireNonNull(newCategories, "Kategori listesi boş olamaz.");
        List<Category> copy = new ArrayList<>(newCategories);
        categories.clear();
        copy.forEach(this::addCategory);
    }

    // ------------------------------------------------------------------
    // ISBN doğrulama (iş kuralı)
    // ------------------------------------------------------------------

    /**
     * Ham ISBN metnini doğrular ve saklama biçimine çevirir: tire ve boşluklar atılır, harfler
     * büyütülür. Veritabanında ISBN ile arama yaparken, kullanıcının tireli yazdığı değeri aynı
     * biçime getirmek için de kullanılır.
     *
     * @param raw ham ISBN (ör. {@code 978-0-306-40615-7}); {@code null} veya boş olabilir
     * @return normalleştirilmiş ISBN (ör. {@code 9780306406157}); girdi boşsa {@code null}
     * @throws ValidationException uzunluk veya sağlama toplamı geçersizse
     */
    public static String normalizeIsbn(String raw) {
        return normalizeAndValidateIsbn(raw);
    }

    private static String normalizeAndValidateIsbn(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        String normalized = raw.replace("-", "").replace(" ", "").toUpperCase(Locale.ROOT);
        boolean valid = switch (normalized.length()) {
            case 10 -> isValidIsbn10(normalized);
            case 13 -> isValidIsbn13(normalized);
            default -> false;
        };
        if (!valid) {
            throw new ValidationException("ISBN", "Geçersiz ISBN: " + raw);
        }
        return normalized;
    }

    /** ISBN-10: ağırlıklı toplam (10..1) 11'e tam bölünmeli; son hane 'X' (=10) olabilir. */
    private static boolean isValidIsbn10(String isbn) {
        int sum = 0;
        for (int i = 0; i < 10; i++) {
            char c = isbn.charAt(i);
            int digit;
            if (c == 'X' && i == 9) {
                digit = 10;
            } else if (c >= '0' && c <= '9') {
                digit = c - '0';
            } else {
                return false;
            }
            sum += digit * (10 - i);
        }
        return sum % 11 == 0;
    }

    /** ISBN-13: haneler sırayla 1 ve 3 ile çarpılıp toplanır; toplam 10'a tam bölünmeli. */
    private static boolean isValidIsbn13(String isbn) {
        int sum = 0;
        for (int i = 0; i < 13; i++) {
            char c = isbn.charAt(i);
            if (c < '0' || c > '9') {
                return false;
            }
            sum += (c - '0') * (i % 2 == 0 ? 1 : 3);
        }
        return sum % 10 == 0;
    }

    @Override
    public String toString() {
        return "Book{id=" + getId() + ", isbn=" + isbn + ", title=" + title + '}';
    }
}
