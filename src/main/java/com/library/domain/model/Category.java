package com.library.domain.model;

import com.library.domain.exception.ValidationException;
import com.library.util.Validation;

/**
 * Kitap kategorisi (tür). Bir kitap birden fazla kategoriye ait olabilir, bir kategoride birçok
 * kitap bulunabilir (çoktan çoğa ilişki; ilişkinin sahibi {@link Book} sınıfıdır).
 *
 * <p><b>Doğrulama kuralı:</b> Ad zorunludur ve en fazla {@value #NAME_MAX_LENGTH} karakterdir.
 * Veritabanında ad benzersizdir ({@code categories.name UNIQUE}); bu kontrol veritabanına ve
 * servis katmanına aittir.</p>
 *
 * <p><b>equals / hashCode:</b> {@link BaseEntity}'den miras alınır (kimliğe dayalı). Kategori adı
 * zamanla düzeltilebilen bir alandır; kimlik değişmediği için eşitlik de değişmez.</p>
 */
public final class Category extends BaseEntity {

    /** Ad alanı için izin verilen en fazla uzunluk ({@code categories.name VARCHAR(100)}). */
    public static final int NAME_MAX_LENGTH = 100;

    private String name;

    /**
     * Boş kategori oluşturur. Veritabanı satırından nesne üretirken (RowMapper) kullanılır;
     * ardından alanlar setter'larla doldurulur.
     */
    public Category() {
        super();
    }

    /**
     * Yeni bir kategori oluşturur.
     *
     * @param name kategori adı
     * @throws ValidationException ad boş veya çok uzunsa
     */
    public Category(String name) {
        super();
        setName(name);
    }

    /**
     * @return kategori adı
     */
    public String getName() {
        return name;
    }

    /**
     * @param name kategori adı (boşlukları kırpılarak saklanır)
     * @throws ValidationException ad boş veya çok uzunsa
     */
    public void setName(String name) {
        this.name = Validation.requireText(name, "Kategori adı", NAME_MAX_LENGTH);
    }

    /**
     * Arayüzdeki seçim kutularında okunabilir görünsün diye adı döndürür.
     */
    @Override
    public String toString() {
        return name;
    }
}
