package com.franquicias.api.domain.port;

import com.franquicias.api.domain.model.Franchise;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.function.UnaryOperator;

public interface FranchiseRepository {

    // lanza ConflictException si el nombre ya existe
    Mono<Franchise> create(Franchise franchise);

    Mono<Franchise> findById(String id);

    Flux<Franchise> findAll();

    // aplica el cambio con bloqueo optimista; vacío si la franquicia no existe
    Mono<Franchise> update(String id, UnaryOperator<Franchise> change);
}
