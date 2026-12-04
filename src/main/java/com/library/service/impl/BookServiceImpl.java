package com.library.service.impl;

import com.library.domain.exception.BusinessRuleException;
import com.library.domain.exception.NotFoundException;
import com.library.domain.model.Author;
import com.library.domain.model.Book;
import com.library.domain.model.Category;
import com.library.domain.model.Publisher;
import com.library.dto.BookDetails;
import com.library.repository.AuthorRepository;
import com.library.repository.BookCopyRepository;
import com.library.repository.BookRepository;
import com.library.repository.CategoryRepository;
import com.library.repository.PublisherRepository;
import com.library.repository.TransactionManager;
import com.library.security.Authorizer;
import com.library.service.BookService;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * {@link BookService} uygulaması. Yazma işlemleri tek transaction içinde çalışır; ISBN
 * benzersizliği önce uygulama düzeyinde denetlenir (anlaşılır hata), veritabanı kısıtı ise yarış
 * durumları için son güvencedir.
 */
public final class BookServiceImpl implements BookService {

    private static final String BOOK_LABEL = "Kitap";
    private static final String PUBLISHER_LABEL = "Yayınevi";
    private static final String AUTHOR_LABEL = "Yazar";
    private static final String CATEGORY_LABEL = "Kategori";

    private final BookRepository bookRepository;
    private final PublisherRepository publisherRepository;
    private final AuthorRepository authorRepository;
    private final CategoryRepository categoryRepository;
    private final BookCopyRepository bookCopyRepository;
    private final TransactionManager transactionManager;
    private final Authorizer authorizer;

    public BookServiceImpl(BookRepository bookRepository,
                           PublisherRepository publisherRepository,
                           AuthorRepository authorRepository,
                           CategoryRepository categoryRepository,
                           BookCopyRepository bookCopyRepository,
                           TransactionManager transactionManager,
                           Authorizer authorizer) {
        this.bookRepository = Objects.requireNonNull(bookRepository, "bookRepository");
        this.publisherRepository = Objects.requireNonNull(publisherRepository, "publisherRepository");
        this.authorRepository = Objects.requireNonNull(authorRepository, "authorRepository");
        this.categoryRepository = Objects.requireNonNull(categoryRepository, "categoryRepository");
        this.bookCopyRepository = Objects.requireNonNull(bookCopyRepository, "bookCopyRepository");
        this.transactionManager = Objects.requireNonNull(transactionManager, "transactionManager");
        this.authorizer = Objects.requireNonNull(authorizer, "authorizer");
    }

    @Override
    public Book createBook(BookDetails details) {
        authorizer.requireStaff();
        Objects.requireNonNull(details, "details");

        return transactionManager.inTransaction(() -> {
            Book book = new Book();
            apply(book, details);
            requireIsbnAvailable(book, null);
            return bookRepository.save(book);
        });
    }

    @Override
    public Book updateBook(Long bookId, BookDetails details) {
        authorizer.requireStaff();
        Objects.requireNonNull(bookId, "bookId");
        Objects.requireNonNull(details, "details");

        return transactionManager.inTransaction(() -> {
            Book book = load(bookId);
            apply(book, details);
            requireIsbnAvailable(book, bookId);
            return bookRepository.save(book);
        });
    }

    @Override
    public void deleteBook(Long bookId) {
        authorizer.requireAdmin();
        Objects.requireNonNull(bookId, "bookId");

        transactionManager.runInTransaction(() -> {
            load(bookId);
            if (!bookCopyRepository.findByBookId(bookId).isEmpty()) {
                throw new BusinessRuleException("Nüshası bulunan kitap silinemez: #" + bookId);
            }
            bookRepository.deleteById(bookId);
        });
    }

    @Override
    public Book getById(Long bookId) {
        authorizer.requireAuthenticated();
        Objects.requireNonNull(bookId, "bookId");
        return load(bookId);
    }

    @Override
    public Optional<Book> findByIsbn(String isbn) {
        authorizer.requireAuthenticated();
        Objects.requireNonNull(isbn, "isbn");
        return bookRepository.findByIsbn(Book.normalizeIsbn(isbn));
    }

    @Override
    public List<Book> searchByTitle(String fragment) {
        authorizer.requireAuthenticated();
        Objects.requireNonNull(fragment, "fragment");
        return bookRepository.searchByTitle(fragment);
    }

    @Override
    public List<Book> listAll() {
        authorizer.requireAuthenticated();
        return bookRepository.findAll();
    }

    private Book load(Long bookId) {
        return bookRepository.findById(bookId).orElseThrow(() -> new NotFoundException(BOOK_LABEL, bookId));
    }

    /** Girdi bilgilerini kitaba uygular; ilişkili kayıtları kimliklerinden çözer. */
    private void apply(Book book, BookDetails details) {
        book.setIsbn(details.isbn());
        book.setTitle(details.title());
        book.setPublishYear(details.publishYear());
        book.setLanguage(details.language());
        book.setPageCount(details.pageCount());
        book.setDescription(details.description());
        book.setPublisher(resolvePublisher(details.publisherId()));
        book.setAuthors(resolveAuthors(details.authorIds()));
        book.setCategories(resolveCategories(details.categoryIds()));
    }

    private Publisher resolvePublisher(Long publisherId) {
        if (publisherId == null) {
            return null;
        }
        return publisherRepository.findById(publisherId)
                .orElseThrow(() -> new NotFoundException(PUBLISHER_LABEL, publisherId));
    }

    private List<Author> resolveAuthors(List<Long> ids) {
        List<Author> result = new ArrayList<>();
        for (Long id : new LinkedHashSet<>(ids)) {
            result.add(authorRepository.findById(id).orElseThrow(() -> new NotFoundException(AUTHOR_LABEL, id)));
        }
        return result;
    }

    private List<Category> resolveCategories(List<Long> ids) {
        List<Category> result = new ArrayList<>();
        for (Long id : new LinkedHashSet<>(ids)) {
            result.add(categoryRepository.findById(id).orElseThrow(() -> new NotFoundException(CATEGORY_LABEL, id)));
        }
        return result;
    }

    private void requireIsbnAvailable(Book book, Long ownId) {
        if (book.getIsbn() == null) {
            return;
        }
        bookRepository.findByIsbn(book.getIsbn())
                .filter(existing -> !existing.getId().equals(ownId))
                .ifPresent(existing -> {
                    throw new BusinessRuleException("Bu ISBN başka bir kitapta kayıtlı: " + book.getIsbn());
                });
    }
}
