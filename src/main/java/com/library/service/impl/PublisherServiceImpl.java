package com.library.service.impl;

import com.library.domain.exception.BusinessRuleException;
import com.library.domain.exception.NotFoundException;
import com.library.domain.model.Publisher;
import com.library.repository.BookRepository;
import com.library.repository.PublisherRepository;
import com.library.repository.TransactionManager;
import com.library.security.Authorizer;
import com.library.service.PublisherService;

import java.util.List;
import java.util.Objects;

public final class PublisherServiceImpl implements PublisherService {

    private static final String LABEL = "Yayınevi";

    private final PublisherRepository publisherRepository;
    private final BookRepository bookRepository;
    private final TransactionManager transactionManager;
    private final Authorizer authorizer;

    public PublisherServiceImpl(PublisherRepository publisherRepository,
                                BookRepository bookRepository,
                                TransactionManager transactionManager,
                                Authorizer authorizer) {
        this.publisherRepository = Objects.requireNonNull(publisherRepository, "publisherRepository");
        this.bookRepository = Objects.requireNonNull(bookRepository, "bookRepository");
        this.transactionManager = Objects.requireNonNull(transactionManager, "transactionManager");
        this.authorizer = Objects.requireNonNull(authorizer, "authorizer");
    }

    @Override
    public Publisher createPublisher(String name) {
        authorizer.requireStaff();
        Publisher draft = new Publisher(name);
        return transactionManager.inTransaction(() -> {
            if (publisherRepository.existsByName(draft.getName())) {
                throw new BusinessRuleException("Bu yayınevi zaten kayıtlı: " + draft.getName());
            }
            return publisherRepository.save(draft);
        });
    }

    @Override
    public Publisher renamePublisher(Long publisherId, String newName) {
        authorizer.requireStaff();
        Objects.requireNonNull(publisherId, "publisherId");
        return transactionManager.inTransaction(() -> {
            Publisher publisher = load(publisherId);
            publisher.setName(newName);
            publisherRepository.findByName(publisher.getName())
                    .filter(other -> !other.getId().equals(publisherId))
                    .ifPresent(other -> {
                        throw new BusinessRuleException("Bu yayınevi adı zaten kullanılıyor: " + other.getName());
                    });
            return publisherRepository.save(publisher);
        });
    }

    @Override
    public void deletePublisher(Long publisherId) {
        authorizer.requireAdmin();
        Objects.requireNonNull(publisherId, "publisherId");
        transactionManager.runInTransaction(() -> {
            load(publisherId);
            if (!bookRepository.findByPublisherId(publisherId).isEmpty()) {
                throw new BusinessRuleException("Kitabı bulunan yayınevi silinemez: #" + publisherId);
            }
            publisherRepository.deleteById(publisherId);
        });
    }

    @Override
    public Publisher getById(Long publisherId) {
        authorizer.requireAuthenticated();
        Objects.requireNonNull(publisherId, "publisherId");
        return load(publisherId);
    }

    @Override
    public List<Publisher> listAll() {
        authorizer.requireAuthenticated();
        return publisherRepository.findAll();
    }

    private Publisher load(Long publisherId) {
        return publisherRepository.findById(publisherId).orElseThrow(() -> new NotFoundException(LABEL, publisherId));
    }
}
