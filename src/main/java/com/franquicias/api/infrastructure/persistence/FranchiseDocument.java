package com.franquicias.api.infrastructure.persistence;

import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.Version;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.util.List;

/**
 * Documento MongoDB. Las sucursales y productos se embeben en la franquicia,
 * por lo que cada operación se persiste de forma atómica en un único documento.
 */
@Document(collection = "franchises")
public record FranchiseDocument(
        @Id String id,
        String name,
        @Indexed(unique = true) String normalizedName,
        List<BranchDocument> branches,
        @Version Long version) {

    public record BranchDocument(String id, String name, List<ProductDocument> products) {
    }

    public record ProductDocument(String id, String name, int stock) {
    }
}
