package com.franquicias.api.domain.exception;

public class NotFoundException extends DomainException {
    public NotFoundException(String message) {
        super(message);
    }

    public static NotFoundException franchise(String id) {
        return new NotFoundException("No existe la franquicia con id " + id);
    }

    public static NotFoundException branch(String id) {
        return new NotFoundException("No existe la sucursal con id " + id);
    }

    public static NotFoundException product(String id) {
        return new NotFoundException("No existe el producto con id " + id);
    }
}
