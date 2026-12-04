package com.library.repository;

import com.library.domain.model.Author;

import java.util.List;

/**
 * {@link Author} varlığı için repository sözleşmesi.
 *
 * <p>Yayınevi ve kategorinin aksine <b>yazar adı benzersiz değildir</b> (aynı adı taşıyan farklı
 * yazarlar olabilir). Bu yüzden ada göre sorgular tek kayıt değil <b>liste</b> döndürür.</p>
 */
public interface AuthorRepository extends Repository<Author, Long> {

    /**
     * Yazarları tam adıyla arar (büyük/küçük harf duyarlı).
     *
     * @param fullName yazarın adı ve soyadı
     * @return eşleşen yazarlar, kimliğe göre sıralı; yoksa boş liste
     */
    List<Author> findByFullName(String fullName);

    /**
     * Adının herhangi bir yerinde verilen metin geçen yazarları arar (büyük/küçük harf duyarsız).
     * Arama metnindeki {@code %} ve {@code _} karakterleri joker değil, düz karakter olarak aranır.
     *
     * <p>Not: Büyük/küçük harf eşlemesi veritabanının yerel ayarına bağlıdır; Türkçe özel harflerde
     * (İ/ı) beklenmedik farklar olabilir.</p>
     *
     * @param fragment aranan metin
     * @return eşleşen yazarlar, ada ve kimliğe göre sıralı; yoksa boş liste
     */
    List<Author> searchByFullName(String fragment);
}
