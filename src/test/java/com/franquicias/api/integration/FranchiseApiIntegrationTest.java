package com.franquicias.api.integration;

import com.franquicias.api.infrastructure.persistence.SpringDataFranchiseRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.http.MediaType;
import org.springframework.test.web.reactive.server.WebTestClient;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.mongodb.MongoDBContainer;
import reactor.core.publisher.Flux;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Levanta la aplicación completa contra un MongoDB real en Docker.
 */
@Testcontainers
// el driver de Mongo avisa con un stack trace cuando el contenedor se apaga al final; no es un error
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = "logging.level.org.mongodb.driver=WARN")
class FranchiseApiIntegrationTest {

    @Container
    @ServiceConnection
    static MongoDBContainer mongo = new MongoDBContainer("mongo:7");

    @Value("${local.server.port}")
    int port;

    @Autowired
    SpringDataFranchiseRepository repository;

    WebTestClient client;

    @BeforeEach
    void setUp() {
        client = WebTestClient.bindToServer().baseUrl("http://localhost:" + port).build();
        repository.deleteAll().block();
    }

    @Test
    void flujoCompleto() {
        String franchiseId = create("/api/franchises", Map.of("name", "Burger Co"));
        String centro = create("/api/franchises/" + franchiseId + "/branches", Map.of("name", "Centro"));
        String norte = create("/api/franchises/" + franchiseId + "/branches", Map.of("name", "Norte"));

        String products = "/api/franchises/" + franchiseId + "/branches/%s/products";
        String papas = create(products.formatted(centro), Map.of("name", "Papas", "stock", 10));
        create(products.formatted(centro), Map.of("name", "Gaseosa", "stock", 50));
        create(products.formatted(norte), Map.of("name", "Hamburguesa", "stock", 7));

        client.patch().uri(products.formatted(centro) + "/" + papas + "/stock")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(Map.of("stock", 80))
                .exchange()
                .expectStatus().isOk();

        client.get().uri("/api/franchises/" + franchiseId + "/top-stock-products")
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.length()").isEqualTo(2)
                .jsonPath("$[0].branchName").isEqualTo("Centro")
                .jsonPath("$[0].productName").isEqualTo("Papas")
                .jsonPath("$[0].stock").isEqualTo(80)
                .jsonPath("$[1].branchName").isEqualTo("Norte")
                .jsonPath("$[1].productName").isEqualTo("Hamburguesa");

        client.delete().uri(products.formatted(centro) + "/" + papas)
                .exchange()
                .expectStatus().isNoContent();

        var saved = repository.findById(franchiseId).block();
        assertThat(saved).isNotNull();
        assertThat(saved.branches()).hasSize(2);
        assertThat(saved.branches().getFirst().products())
                .extracting(p -> p.name())
                .containsExactly("Gaseosa");
    }

    @Test
    void nombreDeFranquiciaDuplicadoDevuelve409() {
        create("/api/franchises", Map.of("name", "Burger Co"));

        client.post().uri("/api/franchises")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(Map.of("name", "BURGER CO"))
                .exchange()
                .expectStatus().isEqualTo(409);
    }

    @Test
    void escriturasConcurrentesNoSePierden() {
        String franchiseId = create("/api/franchises", Map.of("name", "Burger Co"));
        String branchId = create("/api/franchises/" + franchiseId + "/branches", Map.of("name", "Centro"));
        String uri = "/api/franchises/" + franchiseId + "/branches/" + branchId + "/products";

        Flux.range(1, 15)
                .flatMap(i -> org.springframework.web.reactive.function.client.WebClient
                        .create("http://localhost:" + port)
                        .post().uri(uri)
                        .contentType(MediaType.APPLICATION_JSON)
                        .bodyValue(Map.of("name", "Producto " + i, "stock", i))
                        .retrieve()
                        .toBodilessEntity())
                .blockLast();

        var saved = repository.findById(franchiseId).block();
        assertThat(saved.branches().getFirst().products()).hasSize(15);
    }

    private String create(String uri, Map<String, Object> body) {
        return client.post().uri(uri)
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(body)
                .exchange()
                .expectStatus().isCreated()
                .expectBody(Map.class)
                .returnResult()
                .getResponseBody()
                .get("id")
                .toString();
    }
}
