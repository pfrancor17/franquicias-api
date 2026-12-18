package com.franquicias.api.domain.model;

import com.franquicias.api.domain.exception.ConflictException;
import com.franquicias.api.domain.exception.NotFoundException;

import java.util.List;
import java.util.UUID;
import java.util.function.UnaryOperator;
import java.util.stream.Stream;

/**
 * Franquicia: agregado raíz que contiene sus sucursales y, a su vez, los productos. Inmutable.
 */
public record Franchise(String id, String name, List<Branch> branches) {

    public Franchise {
        name = Validations.requireName(name, "la franquicia");
        branches = branches == null ? List.of() : List.copyOf(branches);
    }

    public static Franchise create(String name) {
        return new Franchise(UUID.randomUUID().toString(), name, List.of());
    }

    public Franchise withName(String newName) {
        return new Franchise(id, newName, branches);
    }

    public Franchise addBranch(Branch branch) {
        ensureUniqueBranchName(branch.name(), branch.id());
        return new Franchise(id, name, Stream.concat(branches.stream(), Stream.of(branch)).toList());
    }

    public Franchise updateBranch(String branchId, UnaryOperator<Branch> change) {
        Branch updated = change.apply(findBranch(branchId));
        ensureUniqueBranchName(updated.name(), branchId);
        return new Franchise(id, name, branches.stream()
                .map(b -> b.id().equals(branchId) ? updated : b)
                .toList());
    }

    public Branch findBranch(String branchId) {
        return branches.stream()
                .filter(b -> b.id().equals(branchId))
                .findFirst()
                .orElseThrow(() -> NotFoundException.branch(branchId));
    }

    /**
     * Para cada sucursal, el producto con mayor stock. Las sucursales sin productos no aparecen.
     */
    public List<BranchTopProduct> topStockProductByBranch() {
        return branches.stream()
                .flatMap(branch -> branch.topStockProduct().stream()
                        .map(p -> new BranchTopProduct(branch.id(), branch.name(), p.id(), p.name(), p.stock())))
                .toList();
    }

    private void ensureUniqueBranchName(String branchName, String branchId) {
        boolean duplicated = branches.stream()
                .anyMatch(b -> !b.id().equals(branchId) && Validations.sameName(b.name(), branchName));
        if (duplicated) {
            throw new ConflictException("Ya existe una sucursal llamada '" + branchName + "' en la franquicia");
        }
    }
}
