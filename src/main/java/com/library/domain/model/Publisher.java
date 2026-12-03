package com.library.domain.model;

import com.library.domain.exception.ValidationException;
import com.library.util.Validation;

/**
 * Yayınevi. Bir yayınevi birçok kitap yayımlayabilir; bir kitabın en fazla bir yayınevi vardır.
 *
 * <p><b>Doğrulama kuralı:</b> Ad zorunludur ve en fazla {@value #NAME_MAX_LENGTH} karakterdir.
 * Veritabanında ad benzersizdir ({@code publishers.name UNIQUE}); benzersizlik kontrolü
 * veritabanına ve servis katmanına aittir, entity yalnızca tek bir nesnenin geçerliliğinden
 * sorumludur.</p>
 *
 * <p><b>equals / hashCode:</b> {@link BaseEntity}'den miras alınır (kimliğe dayalı). Ad benzersiz
 * olsa da değiştirilebilir bir alandır; değişebilen alana dayalı eşitlik, koleksiyonlardaki nesneleri
 * bozar. Bu yüzden bilinçli olarak yeniden tanımlanmamıştır.</p>
 */
public final class Publisher extends BaseEntity {

    /** Ad alanı için izin verilen en fazla uzunluk ({@code publishers.name VARCHAR(150)}). */
    public static final int NAME_MAX_LENGTH = 150;

    private String name;

    /**
     * Boş yayınevi oluşturur. Veritabanı satırından nesne üretirken (RowMapper) kullanılır;
     * ardından alanlar setter'larla doldurulur.
     */
    public Publisher() {
        super();
    }

    /**
     * Yeni bir yayınevi oluşturur.
     *
     * @param name yayınevi adı
     * @throws ValidationException ad boş veya çok uzunsa
     */
    public Publisher(String name) {
        super();
        setName(name);
    }

    /**
     * @return yayınevi adı
     */
    public String getName() {
        return name;
    }

    /**
     * @param name yayınevi adı (boşlukları kırpılarak saklanır)
     * @throws ValidationException ad boş veya çok uzunsa
     */
    public void setName(String name) {
        this.name = Validation.requireText(name, "Yayınevi adı", NAME_MAX_LENGTH);
    }

    /**
     * Arayüzdeki seçim kutularında (ComboBox) doğrudan okunabilir görünsün diye adı döndürür.
     */
    @Override
    public String toString() {
        return name;
    }
}
