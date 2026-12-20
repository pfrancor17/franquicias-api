package com.franquicias.api.infrastructure.web;

import com.franquicias.api.application.FranchiseUseCase;
import com.franquicias.api.domain.exception.ConflictException;
import com.franquicias.api.domain.exception.NotFoundException;
import com.franquicias.api.domain.model.Branch;
import com.franquicias.api.domain.model.BranchTopProduct;
import com.franquicias.api.domain.model.Franchise;
import com.franquicias.api.domain.model.Product;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.reactive.server.WebTestClient;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.List;
import java.util.Map;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class FranchiseRouterTest {

    private FranchiseUseCase useCase;
    private WebTestClient client;

    @BeforeEach
    void setUp() {
        useCase = mock(FranchiseUseCase.class);
        client = WebTestClient
                .bindToRouterFunction(new FranchiseRouter().franchiseRoutes(new FranchiseHandler(useCase)))
                .build();
    }

    @Test
    void createFranchiseReturns201WithLocation() {
        when(useCase.createFranchise("Burger Co")).thenReturn(Mono.just(new Franchise("f1", "Burger Co", List.of())));

        client.post().uri("/api/franchises")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(Map.of("name", "Burger Co"))
                .exchange()
                .expectStatus().isCreated()
                .expectHeader().valueMatches("Location", ".*/api/franchises/f1")
                .expectBody()
                .jsonPath("$.id").isEqualTo("f1")
                .jsonPath("$.name").isEqualTo("Burger Co");
    }

    @Test
    void addBranchReturns201() {
        when(useCase.addBranch("f1", "Centro")).thenReturn(Mono.just(new Branch("b1", "Centro", List.of())));

        client.post().uri("/api/franchises/f1/branches")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(Map.of("name", "Centro"))
                .exchange()
                .expectStatus().isCreated()
                .expectBody().jsonPath("$.id").isEqualTo("b1");
    }

    @Test
    void addProductReturns201() {
        when(useCase.addProduct("f1", "b1", "Papas", 10)).thenReturn(Mono.just(new Product("p1", "Papas", 10)));

        client.post().uri("/api/franchises/f1/branches/b1/products")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(Map.of("name", "Papas", "stock", 10))
                .exchange()
                .expectStatus().isCreated()
                .expectBody().jsonPath("$.stock").isEqualTo(10);
    }

    @Test
    void deleteProductReturns204() {
        when(useCase.removeProduct("f1", "b1", "p1")).thenReturn(Mono.empty());

        client.delete().uri("/api/franchises/f1/branches/b1/products/p1")
                .exchange()
                .expectStatus().isNoContent();
    }

    @Test
    void updateStockReturns200() {
        when(useCase.updateProductStock("f1", "b1", "p1", 42)).thenReturn(Mono.just(new Product("p1", "Papas", 42)));

        client.patch().uri("/api/franchises/f1/branches/b1/products/p1/stock")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(Map.of("stock", 42))
                .exchange()
                .expectStatus().isOk()
                .expectBody().jsonPath("$.stock").isEqualTo(42);
    }

    @Test
    void renameEndpointsReturn200() {
        when(useCase.renameFranchise("f1", "Nuevo")).thenReturn(Mono.just(new Franchise("f1", "Nuevo", List.of())));
        when(useCase.renameBranch("f1", "b1", "Nuevo")).thenReturn(Mono.just(new Branch("b1", "Nuevo", List.of())));
        when(useCase.renameProduct("f1", "b1", "p1", "Nuevo")).thenReturn(Mono.just(new Product("p1", "Nuevo", 1)));

        for (String uri : List.of("/api/franchises/f1/name", "/api/franchises/f1/branches/b1/name",
                "/api/franchises/f1/branches/b1/products/p1/name")) {
            client.patch().uri(uri)
                    .contentType(MediaType.APPLICATION_JSON)
                    .bodyValue(Map.of("name", "Nuevo"))
                    .exchange()
                    .expectStatus().isOk()
                    .expectBody().jsonPath("$.name").isEqualTo("Nuevo");
        }
    }

    @Test
    void topStockProductsReturnsList() {
        when(useCase.topStockProductByBranch("f1")).thenReturn(Flux.just(
                new BranchTopProduct("b1", "Centro", "p1", "Papas", 50),
                new BranchTopProduct("b2", "Norte", "p2", "Gaseosa", 30)));

        client.get().uri("/api/franchises/f1/top-stock-products")
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.length()").isEqualTo(2)
                .jsonPath("$[0].branchName").isEqualTo("Centro")
                .jsonPath("$[0].productName").isEqualTo("Papas")
                .jsonPath("$[1].stock").isEqualTo(30);
    }

    @Test
    void errorsAreMappedToHttpStatus() {
        when(useCase.findById("x")).thenReturn(Mono.error(NotFoundException.franchise("x")));
        when(useCase.createFranchise("Dup")).thenReturn(Mono.error(new ConflictException("duplicada")));

        client.get().uri("/api/franchises/x").exchange()
                .expectStatus().isNotFound()
                .expectBody().jsonPath("$.message").isEqualTo("No existe la franquicia con id x");

        client.post().uri("/api/franchises").contentType(MediaType.APPLICATION_JSON)
                .bodyValue(Map.of("name", "Dup")).exchange()
                .expectStatus().isEqualTo(409);

        client.post().uri("/api/franchises").contentType(MediaType.APPLICATION_JSON)
                .bodyValue("{malformado").exchange()
                .expectStatus().isBadRequest();

        client.post().uri("/api/franchises").contentType(MediaType.APPLICATION_JSON)
                .exchange()
                .expectStatus().isBadRequest();
    }

    @Test
    void unsupportedContentTypeReturns415() {
        client.post().uri("/api/franchises").contentType(MediaType.TEXT_PLAIN)
                .bodyValue("Burger Co").exchange()
                .expectStatus().isEqualTo(415)
                .expectBody().jsonPath("$.status").isEqualTo(415);
    }
}
