package com.franquicias.api.application;

import com.franquicias.api.domain.exception.ConflictException;
import com.franquicias.api.domain.exception.InvalidDataException;
import com.franquicias.api.domain.exception.NotFoundException;
import com.franquicias.api.domain.model.Branch;
import com.franquicias.api.domain.model.BranchTopProduct;
import com.franquicias.api.domain.model.Franchise;
import com.franquicias.api.domain.model.Product;
import com.franquicias.api.domain.port.FranchiseRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.UnaryOperator;

import static org.assertj.core.api.Assertions.assertThat;

class FranchiseUseCaseTest {

    private InMemoryFranchiseRepository repository;
    private FranchiseUseCase useCase;

    @BeforeEach
    void setUp() {
        repository = new InMemoryFranchiseRepository();
        useCase = new FranchiseUseCase(repository);
    }

    @Test
    void createsFranchise() {
        StepVerifier.create(useCase.createFranchise("Burger Co"))
                .assertNext(f -> assertThat(f.name()).isEqualTo("Burger Co"))
                .verifyComplete();
    }

    @Test
    void createFranchiseWithInvalidNameFails() {
        StepVerifier.create(useCase.createFranchise(""))
                .expectError(InvalidDataException.class)
                .verify();
    }

    @Test
    void fullFlowAddsBranchAndProductsAndReturnsTopStock() {
        Franchise franchise = useCase.createFranchise("Burger Co").block();
        Branch branch = useCase.addBranch(franchise.id(), "Centro").block();
        Product papas = useCase.addProduct(franchise.id(), branch.id(), "Papas", 10).block();
        useCase.addProduct(franchise.id(), branch.id(), "Gaseosa", 20).block();

        StepVerifier.create(useCase.updateProductStock(franchise.id(), branch.id(), papas.id(), 99))
                .assertNext(p -> assertThat(p.stock()).isEqualTo(99))
                .verifyComplete();

        StepVerifier.create(useCase.topStockProductByBranch(franchise.id()))
                .assertNext(top -> {
                    assertThat(top).isEqualTo(new BranchTopProduct(branch.id(), "Centro", papas.id(), "Papas", 99));
                })
                .verifyComplete();
    }

    @Test
    void renamesFranchiseBranchAndProduct() {
        Franchise franchise = useCase.createFranchise("Burger Co").block();
        Branch branch = useCase.addBranch(franchise.id(), "Centro").block();
        Product papas = useCase.addProduct(franchise.id(), branch.id(), "Papas", 10).block();

        StepVerifier.create(useCase.renameFranchise(franchise.id(), "Burger Inc"))
                .assertNext(f -> assertThat(f.name()).isEqualTo("Burger Inc"))
                .verifyComplete();
        StepVerifier.create(useCase.renameBranch(franchise.id(), branch.id(), "Centro Histórico"))
                .assertNext(b -> assertThat(b.name()).isEqualTo("Centro Histórico"))
                .verifyComplete();
        StepVerifier.create(useCase.renameProduct(franchise.id(), branch.id(), papas.id(), "Papas fritas"))
                .assertNext(p -> assertThat(p.name()).isEqualTo("Papas fritas"))
                .verifyComplete();
    }

    @Test
    void removesProduct() {
        Franchise franchise = useCase.createFranchise("Burger Co").block();
        Branch branch = useCase.addBranch(franchise.id(), "Centro").block();
        Product papas = useCase.addProduct(franchise.id(), branch.id(), "Papas", 10).block();

        StepVerifier.create(useCase.removeProduct(franchise.id(), branch.id(), papas.id())).verifyComplete();

        assertThat(repository.findById(franchise.id()).block().findBranch(branch.id()).products()).isEmpty();
    }

    @Test
    void notFoundErrors() {
        Franchise franchise = useCase.createFranchise("Burger Co").block();

        StepVerifier.create(useCase.addBranch("no-existe", "Centro"))
                .expectError(NotFoundException.class).verify();
        StepVerifier.create(useCase.addProduct(franchise.id(), "no-existe", "Papas", 1))
                .expectError(NotFoundException.class).verify();
        StepVerifier.create(useCase.topStockProductByBranch("no-existe"))
                .expectError(NotFoundException.class).verify();
    }

    @Test
    void duplicatedBranchNameIsConflict() {
        Franchise franchise = useCase.createFranchise("Burger Co").block();
        useCase.addBranch(franchise.id(), "Centro").block();

        StepVerifier.create(useCase.addBranch(franchise.id(), "CENTRO"))
                .expectError(ConflictException.class).verify();
    }

    /** Implementación en memoria del puerto, suficiente para probar los casos de uso. */
    static class InMemoryFranchiseRepository implements FranchiseRepository {
        private final Map<String, Franchise> store = new ConcurrentHashMap<>();

        @Override
        public Mono<Franchise> create(Franchise franchise) {
            return Mono.fromCallable(() -> {
                store.put(franchise.id(), franchise);
                return franchise;
            });
        }

        @Override
        public Mono<Franchise> findById(String id) {
            return Mono.justOrEmpty(store.get(id));
        }

        @Override
        public Flux<Franchise> findAll() {
            return Flux.fromIterable(store.values());
        }

        @Override
        public Mono<Franchise> update(String id, UnaryOperator<Franchise> change) {
            return findById(id).map(change).doOnNext(f -> store.put(id, f));
        }
    }
}
