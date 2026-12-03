package com.library.domain.model;

import com.library.domain.exception.ValidationException;
import com.library.util.Validation;

/**
 * Yazar. Bir yazar birçok kitap yazabilir, bir kitabın birden fazla yazarı olabilir
 * (çoktan çoğa ilişki; ilişkinin sahibi {@link Book} sınıfıdır).
 *
 * <p><b>Doğrulama kuralları:</b> Ad soyad zorunludur ve en fazla {@value #FULL_NAME_MAX_LENGTH}
 * karakterdir. Biyografi isteğe bağlıdır.</p>
 *
 * <p><b>equals / hashCode:</b> {@link BaseEntity}'den miras alınır (kimliğe dayalı). Yazar adı
 * <b>benzersiz değildir</b> (aynı adı taşıyan farklı yazarlar olabilir), bu yüzden ada dayalı bir
 * eşitlik farklı kişileri aynı sayardı. Kimlik tek güvenilir ayırt edicidir.</p>
 */
public final class Author extends BaseEntity {

    /** Ad soyad için izin verilen en fazla uzunluk ({@code authors.full_name VARCHAR(150)}). */
    public static final int FULL_NAME_MAX_LENGTH = 150;

    private String fullName;
    private String biography;

    /**
     * Boş yazar oluşturur. Veritabanı satırından nesne üretirken (RowMapper) kullanılır;
     * ardından alanlar setter'larla doldurulur.
     */
    public Author() {
        super();
    }

    /**
     * Yeni bir yazar oluşturur.
     *
     * @param fullName yazarın adı ve soyadı
     * @throws ValidationException ad boş veya çok uzunsa
     */
    public Author(String fullName) {
        super();
        setFullName(fullName);
    }

    /**
     * @return yazarın adı ve soyadı
     */
    public String getFullName() {
        return fullName;
    }

    /**
     * @param fullName yazarın adı ve soyadı (boşlukları kırpılarak saklanır)
     * @throws ValidationException ad boş veya çok uzunsa
     */
    public void setFullName(String fullName) {
        this.fullName = Validation.requireText(fullName, "Yazar adı", FULL_NAME_MAX_LENGTH);
    }

    /**
     * @return biyografi metni; girilmemişse {@code null}
     */
    public String getBiography() {
        return biography;
    }

    /**
     * @param biography biyografi; boş girilirse {@code null} olarak saklanır
     */
    public void setBiography(String biography) {
        this.biography = Validation.optionalText(biography, "Biyografi", Integer.MAX_VALUE);
    }

    /**
     * Arayüzdeki seçim kutularında okunabilir görünsün diye adı döndürür.
     */
    @Override
    public String toString() {
        return fullName;
    }
}
