package com.library.service.impl;

import com.library.domain.enums.Role;
import com.library.domain.exception.AuthenticationException;
import com.library.domain.exception.AuthorizationException;
import com.library.domain.exception.BusinessRuleException;
import com.library.domain.exception.NotFoundException;
import com.library.domain.exception.ValidationException;
import com.library.domain.model.Author;
import com.library.domain.model.Book;
import com.library.domain.model.BookCopy;
import com.library.domain.model.Category;
import com.library.domain.model.Publisher;
import com.library.dto.BookDetails;
import com.library.repository.AuthorRepository;
import com.library.repository.BookCopyRepository;
import com.library.repository.BookRepository;
import com.library.repository.CategoryRepository;
import com.library.repository.PublisherRepository;
import com.library.repository.TransactionManager;
import com.library.security.AuthenticatedUser;
import com.library.security.Authorizer;
import com.library.security.SessionContext;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class BookServiceImplTest {

    private static final String ISBN = "978-0-306-40615-7";
    private static final String ISBN_NORMALIZED = "9780306406157";

    private final SessionContext session = new SessionContext();

    @Mock
    private BookRepository bookRepository;
    @Mock
    private PublisherRepository publisherRepository;
    @Mock
    private AuthorRepository authorRepository;
    @Mock
    private CategoryRepository categoryRepository;
    @Mock
    private BookCopyRepository bookCopyRepository;
    @Mock
    private TransactionManager transactionManager;

    private BookServiceImpl service;

    @BeforeEach
    void setUp() {
        lenient().when(transactionManager.inTransaction(any())).thenAnswer(inv -> {
            Supplier<?> work = inv.getArgument(0);
            return work.get();
        });
        lenient().doAnswer(inv -> {
            Runnable work = inv.getArgument(0);
            work.run();
            return null;
        }).when(transactionManager).runInTransaction(any());
        lenient().when(bookRepository.save(any(Book.class))).thenAnswer(inv -> inv.getArgument(0));
        service = new BookServiceImpl(bookRepository, publisherRepository, authorRepository,
                categoryRepository, bookCopyRepository, transactionManager, new Authorizer(session));
        loginAs(Role.LIBRARIAN);
    }

    private void loginAs(Role role) {
        session.start(new AuthenticatedUser(5L, "kullanici", "Kullanıcı", role));
    }

    private BookDetails details(String isbn, Long publisherId, List<Long> authorIds, List<Long> categoryIds) {
        return new BookDetails(isbn, "Temiz Kod", publisherId, 2008, "tr", 464, "Açıklama", authorIds, categoryIds);
    }

    private Book storedBook(long id, String isbn) {
        Book book = new Book(isbn, "Eski Başlık");
        book.setId(id);
        return book;
    }

    @Test
    void createBook_resolvesRelationsAndSaves() {
        Publisher publisher = new Publisher("Kodlab");
        Author author = new Author("Robert Martin");
        Category category = new Category("Yazılım");
        when(publisherRepository.findById(1L)).thenReturn(Optional.of(publisher));
        when(authorRepository.findById(2L)).thenReturn(Optional.of(author));
        when(categoryRepository.findById(3L)).thenReturn(Optional.of(category));
        when(bookRepository.findByIsbn(ISBN_NORMALIZED)).thenReturn(Optional.empty());

        Book created = service.createBook(details(ISBN, 1L, List.of(2L, 2L), List.of(3L)));

        assertThat(created.getIsbn()).isEqualTo(ISBN_NORMALIZED);
        assertThat(created.getPublisher()).isSameAs(publisher);
        assertThat(created.getAuthors()).containsExactly(author);
        assertThat(created.getCategories()).containsExactly(category);
    }

    @Test
    void createBook_withoutIsbnAndRelations_isAllowed() {
        Book created = service.createBook(details(null, null, null, null));

        assertThat(created.getIsbn()).isNull();
        assertThat(created.getPublisher()).isNull();
        verify(bookRepository, never()).findByIsbn(any());
    }

    @Test
    void createBook_duplicateIsbn_throwsBusinessRuleException() {
        when(bookRepository.findByIsbn(ISBN_NORMALIZED)).thenReturn(Optional.of(storedBook(9L, ISBN)));

        assertThatThrownBy(() -> service.createBook(details(ISBN, null, null, null)))
                .isInstanceOf(BusinessRuleException.class);
        verify(bookRepository, never()).save(any());
    }

    @Test
    void createBook_unknownRelations_throwNotFoundException() {
        when(publisherRepository.findById(1L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.createBook(details(null, 1L, null, null)))
                .isInstanceOf(NotFoundException.class);

        when(authorRepository.findById(2L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.createBook(details(null, null, List.of(2L), null)))
                .isInstanceOf(NotFoundException.class);
        verify(bookRepository, never()).save(any());
    }

    @Test
    void createBook_invalidIsbn_throwsValidationException() {
        assertThatThrownBy(() -> service.createBook(details("123", null, null, null)))
                .isInstanceOf(ValidationException.class);
    }

    @Test
    void createBook_asMember_isForbidden() {
        loginAs(Role.MEMBER);

        assertThatThrownBy(() -> service.createBook(details(null, null, null, null)))
                .isInstanceOf(AuthorizationException.class);
    }

    @Test
    void updateBook_sameIsbnOnSameBook_isAllowed() {
        Book existing = storedBook(4L, ISBN);
        when(bookRepository.findById(4L)).thenReturn(Optional.of(existing));
        when(bookRepository.findByIsbn(ISBN_NORMALIZED)).thenReturn(Optional.of(existing));

        Book updated = service.updateBook(4L, details(ISBN, null, null, null));

        assertThat(updated.getTitle()).isEqualTo("Temiz Kod");
    }

    @Test
    void updateBook_isbnOwnedByAnotherBook_throwsBusinessRuleException() {
        when(bookRepository.findById(4L)).thenReturn(Optional.of(storedBook(4L, null)));
        when(bookRepository.findByIsbn(ISBN_NORMALIZED)).thenReturn(Optional.of(storedBook(9L, ISBN)));

        assertThatThrownBy(() -> service.updateBook(4L, details(ISBN, null, null, null)))
                .isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void updateBook_unknownBook_throwsNotFoundException() {
        when(bookRepository.findById(404L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.updateBook(404L, details(null, null, null, null)))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void deleteBook_asAdminWithoutCopies_deletes() {
        loginAs(Role.ADMIN);
        when(bookRepository.findById(4L)).thenReturn(Optional.of(storedBook(4L, null)));
        when(bookCopyRepository.findByBookId(4L)).thenReturn(List.of());

        service.deleteBook(4L);

        verify(bookRepository).deleteById(4L);
    }

    @Test
    void deleteBook_withCopies_isRejected() {
        loginAs(Role.ADMIN);
        when(bookRepository.findById(4L)).thenReturn(Optional.of(storedBook(4L, null)));
        when(bookCopyRepository.findByBookId(4L)).thenReturn(List.of(new BookCopy(4L, "BC-1")));

        assertThatThrownBy(() -> service.deleteBook(4L)).isInstanceOf(BusinessRuleException.class);
        verify(bookRepository, never()).deleteById(any());
    }

    @Test
    void deleteBook_asLibrarian_isForbidden() {
        assertThatThrownBy(() -> service.deleteBook(4L)).isInstanceOf(AuthorizationException.class);
    }

    @Test
    void reads_areOpenToMembersButNeedASession() {
        loginAs(Role.MEMBER);
        when(bookRepository.searchByTitle("kod")).thenReturn(List.of(storedBook(1L, null)));
        when(bookRepository.findByIsbn(ISBN_NORMALIZED)).thenReturn(Optional.empty());

        assertThat(service.searchByTitle("kod")).hasSize(1);
        assertThat(service.findByIsbn(ISBN)).isEmpty();

        session.clear();
        assertThatThrownBy(() -> service.searchByTitle("kod")).isInstanceOf(AuthenticationException.class);
        assertThatThrownBy(service::listAll).isInstanceOf(AuthenticationException.class);
    }
}
