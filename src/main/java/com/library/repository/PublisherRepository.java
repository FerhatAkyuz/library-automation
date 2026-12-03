package com.library.repository;

import com.library.domain.model.Publisher;

import java.util.Optional;

/**
 * {@link Publisher} varlığı için repository sözleşmesi. Genel CRUD işlemlerine ek olarak
 * yayınevine özgü sorguları tanımlar.
 */
public interface PublisherRepository extends Repository<Publisher, Long> {

    /**
     * Yayınevini adıyla arar (tam eşleşme, büyük/küçük harf duyarlı; veritabanındaki
     * benzersizlik kuralıyla aynı).
     *
     * @param name yayınevi adı
     * @return bulunan yayınevi veya boş {@link Optional}
     */
    Optional<Publisher> findByName(String name);

    /**
     * @param name yayınevi adı (tam eşleşme)
     * @return bu adla bir yayınevi varsa {@code true}
     */
    boolean existsByName(String name);
}
