package com.franquicias.api.application;

import com.franquicias.api.domain.exception.NotFoundException;
import com.franquicias.api.domain.model.Branch;
import com.franquicias.api.domain.model.BranchTopProduct;
import com.franquicias.api.domain.model.Franchise;
import com.franquicias.api.domain.model.Product;
import com.franquicias.api.domain.port.FranchiseRepository;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.function.UnaryOperator;

/**
 * Casos de uso de franquicias, sucursales y productos.
 * Toda la lógica de negocio vive en el modelo inmutable; aquí se orquesta de forma reactiva.
 */
@Service
public class FranchiseUseCase {

    private final FranchiseRepository repository;

    public FranchiseUseCase(FranchiseRepository repository) {
        this.repository = repository;
    }

    public Mono<Franchise> createFranchise(String name) {
        return Mono.fromCallable(() -> Franchise.create(name))
                .flatMap(repository::create);
    }

    public Flux<Franchise> findAll() {
        return repository.findAll();
    }

    public Mono<Franchise> findById(String franchiseId) {
        return repository.findById(franchiseId)
                .switchIfEmpty(Mono.error(() -> NotFoundException.franchise(franchiseId)));
    }

    public Mono<Franchise> renameFranchise(String franchiseId, String name) {
        return modify(franchiseId, f -> f.withName(name));
    }

    public Mono<Branch> addBranch(String franchiseId, String branchName) {
        return Mono.fromCallable(() -> Branch.create(branchName))
                .flatMap(branch -> modify(franchiseId, f -> f.addBranch(branch))
                        .map(f -> f.findBranch(branch.id())));
    }

    public Mono<Branch> renameBranch(String franchiseId, String branchId, String name) {
        return modify(franchiseId, f -> f.updateBranch(branchId, b -> b.withName(name)))
                .map(f -> f.findBranch(branchId));
    }

    public Mono<Product> addProduct(String franchiseId, String branchId, String name, Integer stock) {
        return Mono.fromCallable(() -> Product.create(name, stock))
                .flatMap(product -> modify(franchiseId, f -> f.updateBranch(branchId, b -> b.addProduct(product)))
                        .map(f -> f.findBranch(branchId).findProduct(product.id())));
    }

    public Mono<Void> removeProduct(String franchiseId, String branchId, String productId) {
        return modify(franchiseId, f -> f.updateBranch(branchId, b -> b.removeProduct(productId)))
                .then();
    }

    public Mono<Product> updateProductStock(String franchiseId, String branchId, String productId, Integer stock) {
        return updateProduct(franchiseId, branchId, productId, p -> p.withStock(stock));
    }

    public Mono<Product> renameProduct(String franchiseId, String branchId, String productId, String name) {
        return updateProduct(franchiseId, branchId, productId, p -> p.withName(name));
    }

    public Flux<BranchTopProduct> topStockProductByBranch(String franchiseId) {
        return findById(franchiseId)
                .flatMapIterable(Franchise::topStockProductByBranch);
    }

    private Mono<Product> updateProduct(String franchiseId, String branchId, String productId,
                                        UnaryOperator<Product> change) {
        return modify(franchiseId, f -> f.updateBranch(branchId, b -> b.updateProduct(productId, change)))
                .map(f -> f.findBranch(branchId).findProduct(productId));
    }

    private Mono<Franchise> modify(String franchiseId, UnaryOperator<Franchise> change) {
        return repository.update(franchiseId, change)
                .switchIfEmpty(Mono.error(() -> NotFoundException.franchise(franchiseId)));
    }
}
