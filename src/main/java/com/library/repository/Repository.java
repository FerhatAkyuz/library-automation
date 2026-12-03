package com.library.repository;

import com.library.domain.model.BaseEntity;

import java.util.List;
import java.util.Optional;

/**
 * Tüm repository'lerin ortak sözleşmesi: bir varlık türü için temel kalıcılık (CRUD) işlemleri.
 *
 * <p><b>Repository deseni:</b> Servis katmanı veriye "nasıl" ulaşıldığını bilmez; yalnızca bu
 * arayüzü bilir. Bugünkü uygulama JDBC'dir ({@code repository.jdbc} paketi); testlerde sahte
 * (in-memory) bir uygulama verilebilir. Bu, Bağımlılığın Tersine Çevrilmesi (DIP) ilkesidir.</p>
 *
 * <p><b>Hata sözleşmesi:</b></p>
 * <ul>
 *   <li>Kayıt yoksa {@code findById} istisna <b>fırlatmaz</b>, {@link Optional#empty()} döner;
 *       "yok"un hata olup olmadığına servis karar verir.</li>
 *   <li>Beklenmeyen veritabanı hataları {@code DataAccessException} olarak yükselir.</li>
 *   <li>Benzersizlik veya ilişki (foreign key) kuralı ihlalleri {@code BusinessRuleException}
 *       olarak yükselir.</li>
 * </ul>
 *
 * @param <T>  yönetilen varlık türü
 * @param <ID> varlığın kimlik türü
 */
public interface Repository<T extends BaseEntity, ID> {

    /**
     * @param id aranan kimlik
     * @return kayıt varsa varlık, yoksa boş {@link Optional}
     */
    Optional<T> findById(ID id);

    /**
     * @return tüm kayıtlar, kimliğe göre artan sırada; kayıt yoksa boş liste
     */
    List<T> findAll();

    /**
     * Varlığı kaydeder: {@link BaseEntity#isNew() yeni} ise ekler (INSERT), değilse günceller
     * (UPDATE). İşlem sonunda aynı nesne, veritabanının ürettiği değerlerle (kimlik, zaman
     * damgaları) doldurulmuş olarak döner.
     *
     * @param entity kaydedilecek varlık
     * @return kaydedilmiş varlık (aynı örnek)
     * @throws com.library.domain.exception.NotFoundException güncellenmek istenen kayıt yoksa
     */
    T save(T entity);

    /**
     * @param id silinecek kaydın kimliği
     * @return kayıt silindiyse {@code true}, böyle bir kayıt yoktuysa {@code false}
     */
    boolean deleteById(ID id);

    /**
     * @param id aranan kimlik
     * @return kayıt varsa {@code true}
     */
    boolean existsById(ID id);

    /**
     * @return toplam kayıt sayısı
     */
    long count();
}
