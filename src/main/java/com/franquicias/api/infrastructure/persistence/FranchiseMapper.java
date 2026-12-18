package com.franquicias.api.infrastructure.persistence;

import com.franquicias.api.domain.model.Branch;
import com.franquicias.api.domain.model.Franchise;
import com.franquicias.api.domain.model.Product;
import com.franquicias.api.infrastructure.persistence.FranchiseDocument.BranchDocument;
import com.franquicias.api.infrastructure.persistence.FranchiseDocument.ProductDocument;

import java.util.List;
import java.util.Locale;

final class FranchiseMapper {

    private FranchiseMapper() {
    }

    static Franchise toDomain(FranchiseDocument doc) {
        return new Franchise(doc.id(), doc.name(), nullSafe(doc.branches()).stream()
                .map(b -> new Branch(b.id(), b.name(), nullSafe(b.products()).stream()
                        .map(p -> new Product(p.id(), p.name(), p.stock()))
                        .toList()))
                .toList());
    }

    static FranchiseDocument toDocument(Franchise franchise, Long version) {
        return new FranchiseDocument(
                franchise.id(),
                franchise.name(),
                franchise.name().toLowerCase(Locale.ROOT),
                franchise.branches().stream()
                        .map(b -> new BranchDocument(b.id(), b.name(), b.products().stream()
                                .map(p -> new ProductDocument(p.id(), p.name(), p.stock()))
                                .toList()))
                        .toList(),
                version);
    }

    private static <T> List<T> nullSafe(List<T> list) {
        return list == null ? List.of() : list;
    }
}
