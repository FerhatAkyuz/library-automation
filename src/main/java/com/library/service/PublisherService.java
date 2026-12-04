package com.library.service;

import com.library.domain.model.Publisher;

import java.util.List;

/**
 * Yayınevi yönetimi. Ekleme ve yeniden adlandırma personel, silme yönetici gerektirir; okuma
 * oturum açmış herkese açıktır. Yayınevi adı benzersizdir.
 */
public interface PublisherService {

    /**
     * @throws com.library.domain.exception.BusinessRuleException ad zaten kullanılıyorsa
     */
    Publisher createPublisher(String name);

    /**
     * @throws com.library.domain.exception.BusinessRuleException ad başka bir yayınevinde kullanılıyorsa
     */
    Publisher renamePublisher(Long publisherId, String newName);

    /**
     * @throws com.library.domain.exception.BusinessRuleException yayınevinin kitabı varsa
     */
    void deletePublisher(Long publisherId);

    Publisher getById(Long publisherId);

    List<Publisher> listAll();
}
