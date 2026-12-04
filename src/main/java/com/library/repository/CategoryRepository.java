package com.library.repository;

import com.library.domain.model.Category;

import java.util.Optional;

/**
 * {@link Category} varlığı için repository sözleşmesi. Kategori adı benzersiz olduğu için
 * ada göre sorgu tek kayıt döndürür.
 */
public interface CategoryRepository extends Repository<Category, Long> {

    /**
     * Kategoriyi adıyla arar (tam eşleşme, büyük/küçük harf duyarlı; veritabanındaki benzersizlik
     * kuralıyla aynı).
     *
     * @param name kategori adı
     * @return bulunan kategori veya boş {@link Optional}
     */
    Optional<Category> findByName(String name);

    /**
     * @param name kategori adı (tam eşleşme)
     * @return bu adla bir kategori varsa {@code true}
     */
    boolean existsByName(String name);
}
