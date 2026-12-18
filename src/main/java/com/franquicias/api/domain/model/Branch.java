package com.franquicias.api.domain.model;

import com.franquicias.api.domain.exception.ConflictException;
import com.franquicias.api.domain.exception.NotFoundException;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.UnaryOperator;
import java.util.stream.Stream;

/**
 * Sucursal de una franquicia con su listado de productos. Inmutable.
 */
public record Branch(String id, String name, List<Product> products) {

    public Branch {
        name = Validations.requireName(name, "la sucursal");
        products = products == null ? List.of() : List.copyOf(products);
    }

    public static Branch create(String name) {
        return new Branch(UUID.randomUUID().toString(), name, List.of());
    }

    public Branch withName(String newName) {
        return new Branch(id, newName, products);
    }

    public Branch addProduct(Product product) {
        ensureUniqueProductName(product.name(), product.id());
        return new Branch(id, name, Stream.concat(products.stream(), Stream.of(product)).toList());
    }

    public Branch removeProduct(String productId) {
        findProduct(productId);
        return new Branch(id, name, products.stream().filter(p -> !p.id().equals(productId)).toList());
    }

    public Branch updateProduct(String productId, UnaryOperator<Product> change) {
        Product updated = change.apply(findProduct(productId));
        ensureUniqueProductName(updated.name(), productId);
        return new Branch(id, name, products.stream()
                .map(p -> p.id().equals(productId) ? updated : p)
                .toList());
    }

    public Product findProduct(String productId) {
        return products.stream()
                .filter(p -> p.id().equals(productId))
                .findFirst()
                .orElseThrow(() -> NotFoundException.product(productId));
    }

    /**
     * Producto con mayor stock de la sucursal. En caso de empate se toma el primero agregado.
     */
    public Optional<Product> topStockProduct() {
        return products.stream().reduce((a, b) -> b.stock() > a.stock() ? b : a);
    }

    private void ensureUniqueProductName(String productName, String productId) {
        boolean duplicated = products.stream()
                .anyMatch(p -> !p.id().equals(productId) && Validations.sameName(p.name(), productName));
        if (duplicated) {
            throw new ConflictException("Ya existe un producto llamado '" + productName + "' en la sucursal");
        }
    }
}
