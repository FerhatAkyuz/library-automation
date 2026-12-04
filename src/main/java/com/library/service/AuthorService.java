package com.library.service;

import com.library.domain.model.Author;

import java.util.List;

/**
 * Yazar yönetimi. Ekleme ve güncelleme personel, silme yönetici gerektirir; okuma oturum açmış
 * herkese açıktır. Yazar adı benzersiz değildir (aynı adlı farklı yazarlar olabilir).
 */
public interface AuthorService {

    Author createAuthor(String fullName, String biography);

    Author updateAuthor(Long authorId, String fullName, String biography);

    /**
     * @throws com.library.domain.exception.BusinessRuleException yazarın kitabı varsa
     */
    void deleteAuthor(Long authorId);

    Author getById(Long authorId);

    List<Author> searchByName(String fragment);

    List<Author> listAll();
}
