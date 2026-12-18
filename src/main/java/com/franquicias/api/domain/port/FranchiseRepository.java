package com.franquicias.api.domain.port;

import com.franquicias.api.domain.model.Franchise;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.function.UnaryOperator;

/**
 * Puerto de salida para la persistencia de franquicias.
 */
public interface FranchiseRepository {

    /** Persiste una franquicia nueva. Falla con ConflictException si el nombre ya existe. */
    Mono<Franchise> create(Franchise franchise);

    Mono<Franchise> findById(String id);

    Flux<Franchise> findAll();

    /**
     * Aplica de forma atómica (bloqueo optimista con reintentos) una transformación sobre la franquicia.
     * Emite vacío si la franquicia no existe.
     */
    Mono<Franchise> update(String id, UnaryOperator<Franchise> change);
}
