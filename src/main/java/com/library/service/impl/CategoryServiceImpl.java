package com.library.service.impl;

import com.library.domain.exception.BusinessRuleException;
import com.library.domain.exception.NotFoundException;
import com.library.domain.model.Category;
import com.library.repository.BookRepository;
import com.library.repository.CategoryRepository;
import com.library.repository.TransactionManager;
import com.library.security.Authorizer;
import com.library.service.CategoryService;

import java.util.List;
import java.util.Objects;

public final class CategoryServiceImpl implements CategoryService {

    private static final String LABEL = "Kategori";

    private final CategoryRepository categoryRepository;
    private final BookRepository bookRepository;
    private final TransactionManager transactionManager;
    private final Authorizer authorizer;

    public CategoryServiceImpl(CategoryRepository categoryRepository,
                               BookRepository bookRepository,
                               TransactionManager transactionManager,
                               Authorizer authorizer) {
        this.categoryRepository = Objects.requireNonNull(categoryRepository, "categoryRepository");
        this.bookRepository = Objects.requireNonNull(bookRepository, "bookRepository");
        this.transactionManager = Objects.requireNonNull(transactionManager, "transactionManager");
        this.authorizer = Objects.requireNonNull(authorizer, "authorizer");
    }

    @Override
    public Category createCategory(String name) {
        authorizer.requireStaff();
        Category draft = new Category(name);
        return transactionManager.inTransaction(() -> {
            if (categoryRepository.existsByName(draft.getName())) {
                throw new BusinessRuleException("Bu kategori zaten kayıtlı: " + draft.getName());
            }
            return categoryRepository.save(draft);
        });
    }

    @Override
    public Category renameCategory(Long categoryId, String newName) {
        authorizer.requireStaff();
        Objects.requireNonNull(categoryId, "categoryId");
        return transactionManager.inTransaction(() -> {
            Category category = load(categoryId);
            category.setName(newName);
            categoryRepository.findByName(category.getName())
                    .filter(other -> !other.getId().equals(categoryId))
                    .ifPresent(other -> {
                        throw new BusinessRuleException("Bu kategori adı zaten kullanılıyor: " + other.getName());
                    });
            return categoryRepository.save(category);
        });
    }

    @Override
    public void deleteCategory(Long categoryId) {
        authorizer.requireAdmin();
        Objects.requireNonNull(categoryId, "categoryId");
        transactionManager.runInTransaction(() -> {
            load(categoryId);
            if (!bookRepository.findByCategoryId(categoryId).isEmpty()) {
                throw new BusinessRuleException("Kitabı bulunan kategori silinemez: #" + categoryId);
            }
            categoryRepository.deleteById(categoryId);
        });
    }

    @Override
    public Category getById(Long categoryId) {
        authorizer.requireAuthenticated();
        Objects.requireNonNull(categoryId, "categoryId");
        return load(categoryId);
    }

    @Override
    public List<Category> listAll() {
        authorizer.requireAuthenticated();
        return categoryRepository.findAll();
    }

    private Category load(Long categoryId) {
        return categoryRepository.findById(categoryId).orElseThrow(() -> new NotFoundException(LABEL, categoryId));
    }
}
