package com.franquicias.api.domain.model;

import java.util.UUID;

/**
 * Producto ofertado en una sucursal. Inmutable: cada cambio devuelve una nueva instancia.
 */
public record Product(String id, String name, int stock) {

    public Product {
        name = Validations.requireName(name, "el producto");
        stock = Validations.requireStock(stock);
    }

    public static Product create(String name, Integer stock) {
        return new Product(UUID.randomUUID().toString(), name, Validations.requireStock(stock));
    }

    public Product withStock(Integer newStock) {
        return new Product(id, name, Validations.requireStock(newStock));
    }

    public Product withName(String newName) {
        return new Product(id, newName, stock);
    }
}
