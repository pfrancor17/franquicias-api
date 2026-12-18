package com.franquicias.api.infrastructure.persistence;

import com.franquicias.api.domain.exception.ConflictException;
import com.franquicias.api.domain.model.Franchise;
import com.franquicias.api.domain.port.FranchiseRepository;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.stereotype.Repository;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.util.retry.Retry;

import java.time.Duration;
import java.util.function.UnaryOperator;

@Repository
public class MongoFranchiseRepositoryAdapter implements FranchiseRepository {

    private static final int MAX_RETRIES = 5;

    private final SpringDataFranchiseRepository repository;

    public MongoFranchiseRepositoryAdapter(SpringDataFranchiseRepository repository) {
        this.repository = repository;
    }

    @Override
    public Mono<Franchise> create(Franchise franchise) {
        return repository.insert(FranchiseMapper.toDocument(franchise, null))
                .onErrorMap(DuplicateKeyException.class, e -> duplicatedName(franchise.name()))
                .map(FranchiseMapper::toDomain);
    }

    @Override
    public Mono<Franchise> findById(String id) {
        return repository.findById(id).map(FranchiseMapper::toDomain);
    }

    @Override
    public Flux<Franchise> findAll() {
        return repository.findAll().map(FranchiseMapper::toDomain);
    }

    @Override
    public Mono<Franchise> update(String id, UnaryOperator<Franchise> change) {
        return repository.findById(id)
                .flatMap(doc -> Mono.fromCallable(() -> change.apply(FranchiseMapper.toDomain(doc)))
                        .flatMap(updated -> repository.save(FranchiseMapper.toDocument(updated, doc.version()))
                                .onErrorMap(DuplicateKeyException.class, e -> duplicatedName(updated.name()))))
                .retryWhen(Retry.backoff(MAX_RETRIES, Duration.ofMillis(20))
                        .filter(OptimisticLockingFailureException.class::isInstance)
                        .onRetryExhaustedThrow((spec, signal) -> signal.failure()))
                .map(FranchiseMapper::toDomain);
    }

    private static ConflictException duplicatedName(String name) {
        return new ConflictException("Ya existe una franquicia llamada '" + name + "'");
    }
}
