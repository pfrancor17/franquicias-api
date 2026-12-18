package com.franquicias.api.infrastructure.web;

import com.franquicias.api.application.FranchiseUseCase;
import com.franquicias.api.domain.exception.InvalidDataException;
import com.franquicias.api.domain.model.Franchise;
import com.franquicias.api.infrastructure.web.dto.NameRequest;
import com.franquicias.api.infrastructure.web.dto.ProductRequest;
import com.franquicias.api.infrastructure.web.dto.StockRequest;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.server.ServerRequest;
import org.springframework.web.reactive.function.server.ServerResponse;
import reactor.core.publisher.Mono;

import java.net.URI;

@Component
public class FranchiseHandler {

    static final String FRANCHISE_ID = "franchiseId";
    static final String BRANCH_ID = "branchId";
    static final String PRODUCT_ID = "productId";

    private final FranchiseUseCase useCase;

    public FranchiseHandler(FranchiseUseCase useCase) {
        this.useCase = useCase;
    }

    public Mono<ServerResponse> createFranchise(ServerRequest request) {
        return body(request, NameRequest.class)
                .flatMap(body -> useCase.createFranchise(body.name()))
                .flatMap(f -> created(request, f.id(), f));
    }

    public Mono<ServerResponse> findAll(ServerRequest request) {
        return ServerResponse.ok().body(useCase.findAll(), Franchise.class);
    }

    public Mono<ServerResponse> findById(ServerRequest request) {
        return useCase.findById(request.pathVariable(FRANCHISE_ID))
                .flatMap(f -> ServerResponse.ok().bodyValue(f));
    }

    public Mono<ServerResponse> renameFranchise(ServerRequest request) {
        return body(request, NameRequest.class)
                .flatMap(body -> useCase.renameFranchise(request.pathVariable(FRANCHISE_ID), body.name()))
                .flatMap(f -> ServerResponse.ok().bodyValue(f));
    }

    public Mono<ServerResponse> addBranch(ServerRequest request) {
        return body(request, NameRequest.class)
                .flatMap(body -> useCase.addBranch(request.pathVariable(FRANCHISE_ID), body.name()))
                .flatMap(b -> created(request, b.id(), b));
    }

    public Mono<ServerResponse> renameBranch(ServerRequest request) {
        return body(request, NameRequest.class)
                .flatMap(body -> useCase.renameBranch(
                        request.pathVariable(FRANCHISE_ID), request.pathVariable(BRANCH_ID), body.name()))
                .flatMap(b -> ServerResponse.ok().bodyValue(b));
    }

    public Mono<ServerResponse> addProduct(ServerRequest request) {
        return body(request, ProductRequest.class)
                .flatMap(body -> useCase.addProduct(
                        request.pathVariable(FRANCHISE_ID), request.pathVariable(BRANCH_ID), body.name(), body.stock()))
                .flatMap(p -> created(request, p.id(), p));
    }

    public Mono<ServerResponse> removeProduct(ServerRequest request) {
        return useCase.removeProduct(
                        request.pathVariable(FRANCHISE_ID), request.pathVariable(BRANCH_ID), request.pathVariable(PRODUCT_ID))
                .then(ServerResponse.noContent().build());
    }

    public Mono<ServerResponse> updateProductStock(ServerRequest request) {
        return body(request, StockRequest.class)
                .flatMap(body -> useCase.updateProductStock(
                        request.pathVariable(FRANCHISE_ID), request.pathVariable(BRANCH_ID),
                        request.pathVariable(PRODUCT_ID), body.stock()))
                .flatMap(p -> ServerResponse.ok().bodyValue(p));
    }

    public Mono<ServerResponse> renameProduct(ServerRequest request) {
        return body(request, NameRequest.class)
                .flatMap(body -> useCase.renameProduct(
                        request.pathVariable(FRANCHISE_ID), request.pathVariable(BRANCH_ID),
                        request.pathVariable(PRODUCT_ID), body.name()))
                .flatMap(p -> ServerResponse.ok().bodyValue(p));
    }

    public Mono<ServerResponse> topStockProducts(ServerRequest request) {
        return useCase.topStockProductByBranch(request.pathVariable(FRANCHISE_ID))
                .collectList()
                .flatMap(list -> ServerResponse.ok().bodyValue(list));
    }

    private static <T> Mono<T> body(ServerRequest request, Class<T> type) {
        return request.bodyToMono(type)
                .switchIfEmpty(Mono.error(() -> new InvalidDataException("El cuerpo de la petición es obligatorio")));
    }

    private static Mono<ServerResponse> created(ServerRequest request, String id, Object body) {
        URI location = request.uriBuilder().path("/{id}").build(id);
        return ServerResponse.created(location).bodyValue(body);
    }
}
