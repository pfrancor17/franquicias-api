package com.franquicias.api.domain.model;

import com.franquicias.api.domain.exception.InvalidDataException;

final class Validations {

    static final int MAX_NAME_LENGTH = 100;

    private Validations() {
    }

    static String requireName(String name, String field) {
        if (name == null || name.isBlank()) {
            throw new InvalidDataException("El nombre de " + field + " es obligatorio");
        }
        String trimmed = name.trim();
        if (trimmed.length() > MAX_NAME_LENGTH) {
            throw new InvalidDataException("El nombre de " + field + " no puede superar " + MAX_NAME_LENGTH + " caracteres");
        }
        return trimmed;
    }

    static int requireStock(Integer stock) {
        if (stock == null || stock < 0) {
            throw new InvalidDataException("El stock debe ser un número mayor o igual a 0");
        }
        return stock;
    }

    static boolean sameName(String a, String b) {
        return a.equalsIgnoreCase(b);
    }
}
