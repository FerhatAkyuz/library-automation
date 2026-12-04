package com.library.service;

import com.library.domain.model.Category;

import java.util.List;

/**
 * Kategori yönetimi. Ekleme ve yeniden adlandırma personel, silme yönetici gerektirir; okuma
 * oturum açmış herkese açıktır. Kategori adı benzersizdir.
 */
public interface CategoryService {

    /**
     * @throws com.library.domain.exception.BusinessRuleException ad zaten kullanılıyorsa
     */
    Category createCategory(String name);

    /**
     * @throws com.library.domain.exception.BusinessRuleException ad başka bir kategoride kullanılıyorsa
     */
    Category renameCategory(Long categoryId, String newName);

    /**
     * @throws com.library.domain.exception.BusinessRuleException kategoride kitap varsa
     */
    void deleteCategory(Long categoryId);

    Category getById(Long categoryId);

    List<Category> listAll();
}
