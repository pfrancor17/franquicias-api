package com.franquicias.api.domain.model;

/**
 * Producto con mayor stock de una sucursal, indicando a qué sucursal pertenece.
 */
public record BranchTopProduct(String branchId, String branchName, String productId, String productName, int stock) {
}
