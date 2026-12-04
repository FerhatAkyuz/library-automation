package com.library.service.impl;

import com.library.domain.enums.CopyStatus;
import com.library.domain.enums.Role;
import com.library.domain.exception.AuthorizationException;
import com.library.domain.exception.BusinessRuleException;
import com.library.domain.exception.NotFoundException;
import com.library.domain.model.BookCopy;
import com.library.domain.model.Loan;
import com.library.repository.BookCopyRepository;
import com.library.repository.BookRepository;
import com.library.repository.LoanRepository;
import com.library.repository.TransactionManager;
import com.library.security.AuthenticatedUser;
import com.library.security.Authorizer;
import com.library.security.SessionContext;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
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
class BookCopyServiceImplTest {

    private final SessionContext session = new SessionContext();

    @Mock
    private BookCopyRepository bookCopyRepository;
    @Mock
    private BookRepository bookRepository;
    @Mock
    private LoanRepository loanRepository;
    @Mock
    private TransactionManager transactionManager;

    private BookCopyServiceImpl service;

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
        lenient().when(bookCopyRepository.save(any(BookCopy.class))).thenAnswer(inv -> inv.getArgument(0));
        service = new BookCopyServiceImpl(bookCopyRepository, bookRepository, loanRepository,
                transactionManager, new Authorizer(session));
        loginAs(Role.LIBRARIAN);
    }

    private void loginAs(Role role) {
        session.start(new AuthenticatedUser(5L, "kullanici", "Kullanıcı", role));
    }

    private BookCopy copy(long id, CopyStatus status) {
        BookCopy copy = new BookCopy(1L, "BC-" + id);
        copy.setId(id);
        copy.setStatus(status);
        return copy;
    }

    @Test
    void addCopy_validInput_savesAvailableCopy() {
        when(bookRepository.existsById(1L)).thenReturn(true);
        when(bookCopyRepository.existsByBarcode("BC-1")).thenReturn(false);

        BookCopy created = service.addCopy(1L, " BC-1 ", "A-01");

        assertThat(created.getBarcode()).isEqualTo("BC-1");
        assertThat(created.getShelfLocation()).isEqualTo("A-01");
        assertThat(created.getStatus()).isEqualTo(CopyStatus.AVAILABLE);
    }

    @Test
    void addCopy_unknownBook_throwsNotFoundException() {
        when(bookRepository.existsById(1L)).thenReturn(false);

        assertThatThrownBy(() -> service.addCopy(1L, "BC-1", null)).isInstanceOf(NotFoundException.class);
        verify(bookCopyRepository, never()).save(any());
    }

    @Test
    void addCopy_duplicateBarcode_throwsBusinessRuleException() {
        when(bookRepository.existsById(1L)).thenReturn(true);
        when(bookCopyRepository.existsByBarcode("BC-1")).thenReturn(true);

        assertThatThrownBy(() -> service.addCopy(1L, "BC-1", null)).isInstanceOf(BusinessRuleException.class);
        verify(bookCopyRepository, never()).save(any());
    }

    @Test
    void addCopy_asMember_isForbidden() {
        loginAs(Role.MEMBER);

        assertThatThrownBy(() -> service.addCopy(1L, "BC-1", null)).isInstanceOf(AuthorizationException.class);
    }

    @Test
    void markLost_availableCopy_becomesLost() {
        when(bookCopyRepository.findByIdForUpdate(7L)).thenReturn(Optional.of(copy(7L, CopyStatus.AVAILABLE)));

        assertThat(service.markLost(7L).getStatus()).isEqualTo(CopyStatus.LOST);
    }

    @Test
    void markLost_loanedCopy_isRejected() {
        when(bookCopyRepository.findByIdForUpdate(7L)).thenReturn(Optional.of(copy(7L, CopyStatus.LOANED)));

        assertThatThrownBy(() -> service.markLost(7L)).isInstanceOf(BusinessRuleException.class);
        verify(bookCopyRepository, never()).save(any());
    }

    @Test
    void markDamagedThenRecovered_roundTripsToAvailable() {
        BookCopy copy = copy(7L, CopyStatus.AVAILABLE);
        when(bookCopyRepository.findByIdForUpdate(7L)).thenReturn(Optional.of(copy));

        assertThat(service.markDamaged(7L).getStatus()).isEqualTo(CopyStatus.DAMAGED);
        assertThat(service.markRecovered(7L).getStatus()).isEqualTo(CopyStatus.AVAILABLE);
    }

    @Test
    void markRecovered_availableCopy_isRejected() {
        when(bookCopyRepository.findByIdForUpdate(7L)).thenReturn(Optional.of(copy(7L, CopyStatus.AVAILABLE)));

        assertThatThrownBy(() -> service.markRecovered(7L)).isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void markLost_unknownCopy_throwsNotFoundException() {
        when(bookCopyRepository.findByIdForUpdate(404L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.markLost(404L)).isInstanceOf(NotFoundException.class);
    }

    @Test
    void updateShelfLocation_changesLocation() {
        when(bookCopyRepository.findByIdForUpdate(7L)).thenReturn(Optional.of(copy(7L, CopyStatus.AVAILABLE)));

        assertThat(service.updateShelfLocation(7L, "C-09").getShelfLocation()).isEqualTo("C-09");
    }

    @Test
    void removeCopy_withLoanHistory_isRejected() {
        loginAs(Role.ADMIN);
        when(bookCopyRepository.findByIdForUpdate(7L)).thenReturn(Optional.of(copy(7L, CopyStatus.AVAILABLE)));
        when(loanRepository.findByCopyId(7L)).thenReturn(
                List.of(new Loan(1L, 7L, 5L, LocalDate.of(2026, 1, 1), LocalDate.of(2026, 1, 15))));

        assertThatThrownBy(() -> service.removeCopy(7L)).isInstanceOf(BusinessRuleException.class);
        verify(bookCopyRepository, never()).deleteById(any());
    }

    @Test
    void removeCopy_withoutHistory_deletes_andLibrarianIsForbidden() {
        loginAs(Role.ADMIN);
        when(bookCopyRepository.findByIdForUpdate(7L)).thenReturn(Optional.of(copy(7L, CopyStatus.AVAILABLE)));
        when(loanRepository.findByCopyId(7L)).thenReturn(List.of());

        service.removeCopy(7L);
        verify(bookCopyRepository).deleteById(7L);

        loginAs(Role.LIBRARIAN);
        assertThatThrownBy(() -> service.removeCopy(7L)).isInstanceOf(AuthorizationException.class);
    }

    @Test
    void countAvailable_delegatesWithAvailableStatus_forAnyRole() {
        loginAs(Role.MEMBER);
        when(bookCopyRepository.countByBookIdAndStatus(1L, CopyStatus.AVAILABLE)).thenReturn(3L);

        assertThat(service.countAvailable(1L)).isEqualTo(3L);
    }
}
