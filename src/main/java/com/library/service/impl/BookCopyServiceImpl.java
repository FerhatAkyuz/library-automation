package com.library.service.impl;

import com.library.domain.enums.CopyStatus;
import com.library.domain.exception.BusinessRuleException;
import com.library.domain.exception.NotFoundException;
import com.library.domain.model.BookCopy;
import com.library.repository.BookCopyRepository;
import com.library.repository.BookRepository;
import com.library.repository.LoanRepository;
import com.library.repository.TransactionManager;
import com.library.security.Authorizer;
import com.library.service.BookCopyService;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Consumer;

/**
 * {@link BookCopyService} uygulaması. Durum değiştiren işlemler nüshayı satır kilidiyle okur;
 * böylece aynı anda yapılan bir ödünç/iade işlemiyle çakışmaz.
 */
public final class BookCopyServiceImpl implements BookCopyService {

    private static final String COPY_LABEL = "Nüsha";
    private static final String BOOK_LABEL = "Kitap";

    private final BookCopyRepository bookCopyRepository;
    private final BookRepository bookRepository;
    private final LoanRepository loanRepository;
    private final TransactionManager transactionManager;
    private final Authorizer authorizer;

    public BookCopyServiceImpl(BookCopyRepository bookCopyRepository,
                               BookRepository bookRepository,
                               LoanRepository loanRepository,
                               TransactionManager transactionManager,
                               Authorizer authorizer) {
        this.bookCopyRepository = Objects.requireNonNull(bookCopyRepository, "bookCopyRepository");
        this.bookRepository = Objects.requireNonNull(bookRepository, "bookRepository");
        this.loanRepository = Objects.requireNonNull(loanRepository, "loanRepository");
        this.transactionManager = Objects.requireNonNull(transactionManager, "transactionManager");
        this.authorizer = Objects.requireNonNull(authorizer, "authorizer");
    }

    @Override
    public BookCopy addCopy(Long bookId, String barcode, String shelfLocation) {
        authorizer.requireStaff();
        Objects.requireNonNull(bookId, "bookId");
        BookCopy draft = new BookCopy(bookId, barcode);
        draft.setShelfLocation(shelfLocation);

        return transactionManager.inTransaction(() -> {
            if (!bookRepository.existsById(bookId)) {
                throw new NotFoundException(BOOK_LABEL, bookId);
            }
            if (bookCopyRepository.existsByBarcode(draft.getBarcode())) {
                throw new BusinessRuleException("Bu barkod zaten kayıtlı: " + draft.getBarcode());
            }
            return bookCopyRepository.save(draft);
        });
    }

    @Override
    public BookCopy updateShelfLocation(Long copyId, String shelfLocation) {
        authorizer.requireStaff();
        return modify(copyId, copy -> copy.setShelfLocation(shelfLocation));
    }

    @Override
    public BookCopy markLost(Long copyId) {
        authorizer.requireStaff();
        return modify(copyId, copy -> {
            requireNotLoaned(copy, "kayıp işaretlenemez");
            copy.markLost();
        });
    }

    @Override
    public BookCopy markDamaged(Long copyId) {
        authorizer.requireStaff();
        return modify(copyId, BookCopy::markDamaged);
    }

    @Override
    public BookCopy markRecovered(Long copyId) {
        authorizer.requireStaff();
        return modify(copyId, BookCopy::markRecovered);
    }

    @Override
    public void removeCopy(Long copyId) {
        authorizer.requireAdmin();
        Objects.requireNonNull(copyId, "copyId");

        transactionManager.runInTransaction(() -> {
            lock(copyId);
            if (!loanRepository.findByCopyId(copyId).isEmpty()) {
                throw new BusinessRuleException("Ödünç geçmişi olan nüsha silinemez: #" + copyId);
            }
            bookCopyRepository.deleteById(copyId);
        });
    }

    @Override
    public BookCopy getById(Long copyId) {
        authorizer.requireAuthenticated();
        Objects.requireNonNull(copyId, "copyId");
        return bookCopyRepository.findById(copyId).orElseThrow(() -> new NotFoundException(COPY_LABEL, copyId));
    }

    @Override
    public Optional<BookCopy> findByBarcode(String barcode) {
        authorizer.requireAuthenticated();
        Objects.requireNonNull(barcode, "barcode");
        return bookCopyRepository.findByBarcode(barcode.strip());
    }

    @Override
    public List<BookCopy> listByBookId(Long bookId) {
        authorizer.requireAuthenticated();
        Objects.requireNonNull(bookId, "bookId");
        return bookCopyRepository.findByBookId(bookId);
    }

    @Override
    public long countAvailable(Long bookId) {
        authorizer.requireAuthenticated();
        Objects.requireNonNull(bookId, "bookId");
        return bookCopyRepository.countByBookIdAndStatus(bookId, CopyStatus.AVAILABLE);
    }

    /** Nüshayı kilitler, değişikliği uygular ve kaydeder (tek transaction). */
    private BookCopy modify(Long copyId, Consumer<BookCopy> change) {
        Objects.requireNonNull(copyId, "copyId");
        return transactionManager.inTransaction(() -> {
            BookCopy copy = lock(copyId);
            change.accept(copy);
            return bookCopyRepository.save(copy);
        });
    }

    private BookCopy lock(Long copyId) {
        return bookCopyRepository.findByIdForUpdate(copyId)
                .orElseThrow(() -> new NotFoundException(COPY_LABEL, copyId));
    }

    private static void requireNotLoaned(BookCopy copy, String action) {
        if (copy.getStatus() == CopyStatus.LOANED) {
            throw new BusinessRuleException(
                    "Ödünçteki nüsha " + action + "; önce iade alınmalı: " + copy.getBarcode());
        }
    }
}
