package com.library.service;

import com.library.domain.model.Book;
import com.library.dto.BookDetails;

import java.util.List;
import java.util.Optional;

/**
 * Kitap kataloğu yönetimi. Okuma işlemleri oturum açmış her kullanıcıya (üye dahil) açıktır;
 * ekleme ve güncelleme personel, silme yönetici gerektirir.
 */
public interface BookService {

    /**
     * @throws com.library.domain.exception.BusinessRuleException ISBN başka bir kitapta kayıtlıysa
     * @throws com.library.domain.exception.NotFoundException     yayınevi, yazar veya kategori yoksa
     */
    Book createBook(BookDetails details);

    /**
     * @throws com.library.domain.exception.NotFoundException     kitap, yayınevi, yazar veya kategori yoksa
     * @throws com.library.domain.exception.BusinessRuleException ISBN başka bir kitapta kayıtlıysa
     */
    Book updateBook(Long bookId, BookDetails details);

    /**
     * Kitabı siler (yönetici).
     *
     * @throws com.library.domain.exception.BusinessRuleException kitabın nüshaları varsa
     */
    void deleteBook(Long bookId);

    Book getById(Long bookId);

    Optional<Book> findByIsbn(String isbn);

    List<Book> searchByTitle(String fragment);

    List<Book> listAll();
}
