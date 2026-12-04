package com.library.service.impl;

import com.library.domain.exception.BusinessRuleException;
import com.library.domain.exception.NotFoundException;
import com.library.domain.model.Author;
import com.library.repository.AuthorRepository;
import com.library.repository.BookRepository;
import com.library.repository.TransactionManager;
import com.library.security.Authorizer;
import com.library.service.AuthorService;

import java.util.List;
import java.util.Objects;

public final class AuthorServiceImpl implements AuthorService {

    private static final String LABEL = "Yazar";

    private final AuthorRepository authorRepository;
    private final BookRepository bookRepository;
    private final TransactionManager transactionManager;
    private final Authorizer authorizer;

    public AuthorServiceImpl(AuthorRepository authorRepository,
                             BookRepository bookRepository,
                             TransactionManager transactionManager,
                             Authorizer authorizer) {
        this.authorRepository = Objects.requireNonNull(authorRepository, "authorRepository");
        this.bookRepository = Objects.requireNonNull(bookRepository, "bookRepository");
        this.transactionManager = Objects.requireNonNull(transactionManager, "transactionManager");
        this.authorizer = Objects.requireNonNull(authorizer, "authorizer");
    }

    @Override
    public Author createAuthor(String fullName, String biography) {
        authorizer.requireStaff();
        Author author = new Author(fullName);
        author.setBiography(biography);
        return authorRepository.save(author);
    }

    @Override
    public Author updateAuthor(Long authorId, String fullName, String biography) {
        authorizer.requireStaff();
        Objects.requireNonNull(authorId, "authorId");
        return transactionManager.inTransaction(() -> {
            Author author = load(authorId);
            author.setFullName(fullName);
            author.setBiography(biography);
            return authorRepository.save(author);
        });
    }

    @Override
    public void deleteAuthor(Long authorId) {
        authorizer.requireAdmin();
        Objects.requireNonNull(authorId, "authorId");
        transactionManager.runInTransaction(() -> {
            load(authorId);
            if (!bookRepository.findByAuthorId(authorId).isEmpty()) {
                throw new BusinessRuleException("Kitabı bulunan yazar silinemez: #" + authorId);
            }
            authorRepository.deleteById(authorId);
        });
    }

    @Override
    public Author getById(Long authorId) {
        authorizer.requireAuthenticated();
        Objects.requireNonNull(authorId, "authorId");
        return load(authorId);
    }

    @Override
    public List<Author> searchByName(String fragment) {
        authorizer.requireAuthenticated();
        Objects.requireNonNull(fragment, "fragment");
        return authorRepository.searchByFullName(fragment);
    }

    @Override
    public List<Author> listAll() {
        authorizer.requireAuthenticated();
        return authorRepository.findAll();
    }

    private Author load(Long authorId) {
        return authorRepository.findById(authorId).orElseThrow(() -> new NotFoundException(LABEL, authorId));
    }
}
