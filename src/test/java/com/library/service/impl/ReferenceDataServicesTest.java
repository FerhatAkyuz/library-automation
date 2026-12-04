package com.library.service.impl;

import com.library.domain.enums.Role;
import com.library.domain.exception.AuthorizationException;
import com.library.domain.exception.BusinessRuleException;
import com.library.domain.exception.NotFoundException;
import com.library.domain.model.Author;
import com.library.domain.model.Book;
import com.library.domain.model.Category;
import com.library.domain.model.Publisher;
import com.library.repository.AuthorRepository;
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

/** Yazar, kategori ve yayınevi servislerinin birim testleri (aynı kalıbı paylaştıkları için tek dosya). */
@ExtendWith(MockitoExtension.class)
class ReferenceDataServicesTest {

    private final SessionContext session = new SessionContext();

    @Mock
    private AuthorRepository authorRepository;
    @Mock
    private CategoryRepository categoryRepository;
    @Mock
    private PublisherRepository publisherRepository;
    @Mock
    private BookRepository bookRepository;
    @Mock
    private TransactionManager transactionManager;

    private AuthorServiceImpl authors;
    private CategoryServiceImpl categories;
    private PublisherServiceImpl publishers;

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
        lenient().when(authorRepository.save(any(Author.class))).thenAnswer(inv -> inv.getArgument(0));
        lenient().when(categoryRepository.save(any(Category.class))).thenAnswer(inv -> inv.getArgument(0));
        lenient().when(publisherRepository.save(any(Publisher.class))).thenAnswer(inv -> inv.getArgument(0));
        Authorizer authorizer = new Authorizer(session);
        authors = new AuthorServiceImpl(authorRepository, bookRepository, transactionManager, authorizer);
        categories = new CategoryServiceImpl(categoryRepository, bookRepository, transactionManager, authorizer);
        publishers = new PublisherServiceImpl(publisherRepository, bookRepository, transactionManager, authorizer);
        loginAs(Role.LIBRARIAN);
    }

    private void loginAs(Role role) {
        session.start(new AuthenticatedUser(5L, "kullanici", "Kullanıcı", role));
    }

    private static <T extends com.library.domain.model.BaseEntity> T withId(T entity, long id) {
        entity.setId(id);
        return entity;
    }

    // ---- Yazar

    @Test
    void createAuthor_savesTrimmedNameAndBiography() {
        Author created = authors.createAuthor("  Robert Martin ", "Yazılım uzmanı");

        assertThat(created.getFullName()).isEqualTo("Robert Martin");
        assertThat(created.getBiography()).isEqualTo("Yazılım uzmanı");
    }

    @Test
    void updateAuthor_unknownAuthor_throwsNotFoundException() {
        when(authorRepository.findById(404L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> authors.updateAuthor(404L, "Ad", null)).isInstanceOf(NotFoundException.class);
    }

    @Test
    void deleteAuthor_withBooks_isRejected_andWithoutBooksDeletes() {
        loginAs(Role.ADMIN);
        when(authorRepository.findById(1L)).thenReturn(Optional.of(withId(new Author("Bir"), 1L)));
        when(authorRepository.findById(2L)).thenReturn(Optional.of(withId(new Author("Iki"), 2L)));
        when(bookRepository.findByAuthorId(1L)).thenReturn(List.of(new Book("Kitap")));
        when(bookRepository.findByAuthorId(2L)).thenReturn(List.of());

        assertThatThrownBy(() -> authors.deleteAuthor(1L)).isInstanceOf(BusinessRuleException.class);
        verify(authorRepository, never()).deleteById(1L);

        authors.deleteAuthor(2L);
        verify(authorRepository).deleteById(2L);
    }

    @Test
    void deleteAuthor_asLibrarian_isForbidden() {
        assertThatThrownBy(() -> authors.deleteAuthor(1L)).isInstanceOf(AuthorizationException.class);
    }

    @Test
    void authorReads_areOpenToMembers() {
        loginAs(Role.MEMBER);
        when(authorRepository.searchByFullName("mar")).thenReturn(List.of(new Author("Martin")));

        assertThat(authors.searchByName("mar")).hasSize(1);
        assertThatThrownBy(() -> authors.createAuthor("Yeni", null)).isInstanceOf(AuthorizationException.class);
    }

    // ---- Kategori

    @Test
    void createCategory_duplicateName_isRejected() {
        when(categoryRepository.existsByName("Roman")).thenReturn(true);

        assertThatThrownBy(() -> categories.createCategory("Roman")).isInstanceOf(BusinessRuleException.class);
        verify(categoryRepository, never()).save(any());
    }

    @Test
    void createCategory_newName_saves() {
        when(categoryRepository.existsByName("Roman")).thenReturn(false);

        assertThat(categories.createCategory(" Roman ").getName()).isEqualTo("Roman");
    }

    @Test
    void renameCategory_nameUsedByAnother_isRejected_sameOwnerAllowed() {
        Category target = withId(new Category("Eski"), 1L);
        when(categoryRepository.findById(1L)).thenReturn(Optional.of(target));
        when(categoryRepository.findByName("Roman")).thenReturn(Optional.of(withId(new Category("Roman"), 2L)));

        assertThatThrownBy(() -> categories.renameCategory(1L, "Roman")).isInstanceOf(BusinessRuleException.class);

        when(categoryRepository.findByName("Eski2")).thenReturn(Optional.of(target));
        assertThat(categories.renameCategory(1L, "Eski2").getName()).isEqualTo("Eski2");
    }

    @Test
    void deleteCategory_withBooks_isRejected() {
        loginAs(Role.ADMIN);
        when(categoryRepository.findById(1L)).thenReturn(Optional.of(withId(new Category("Roman"), 1L)));
        when(bookRepository.findByCategoryId(1L)).thenReturn(List.of(new Book("Kitap")));

        assertThatThrownBy(() -> categories.deleteCategory(1L)).isInstanceOf(BusinessRuleException.class);
        verify(categoryRepository, never()).deleteById(any());
    }

    // ---- Yayınevi

    @Test
    void createPublisher_duplicateName_isRejected() {
        when(publisherRepository.existsByName("Kodlab")).thenReturn(true);

        assertThatThrownBy(() -> publishers.createPublisher("Kodlab")).isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void renamePublisher_nameUsedByAnother_isRejected() {
        when(publisherRepository.findById(1L)).thenReturn(Optional.of(withId(new Publisher("Eski"), 1L)));
        when(publisherRepository.findByName("Kodlab")).thenReturn(Optional.of(withId(new Publisher("Kodlab"), 2L)));

        assertThatThrownBy(() -> publishers.renamePublisher(1L, "Kodlab")).isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void deletePublisher_withBooks_isRejected_andWithoutBooksDeletes() {
        loginAs(Role.ADMIN);
        when(publisherRepository.findById(1L)).thenReturn(Optional.of(withId(new Publisher("A"), 1L)));
        when(publisherRepository.findById(2L)).thenReturn(Optional.of(withId(new Publisher("B"), 2L)));
        when(bookRepository.findByPublisherId(1L)).thenReturn(List.of(new Book("Kitap")));
        when(bookRepository.findByPublisherId(2L)).thenReturn(List.of());

        assertThatThrownBy(() -> publishers.deletePublisher(1L)).isInstanceOf(BusinessRuleException.class);
        publishers.deletePublisher(2L);
        verify(publisherRepository).deleteById(2L);
    }

    @Test
    void publisherWrites_asMember_areForbidden() {
        loginAs(Role.MEMBER);

        assertThatThrownBy(() -> publishers.createPublisher("Yeni")).isInstanceOf(AuthorizationException.class);
        assertThatThrownBy(() -> categories.createCategory("Yeni")).isInstanceOf(AuthorizationException.class);
    }
}
