package com.franquicias.api.infrastructure.web;

import com.franquicias.api.domain.exception.ConflictException;
import com.franquicias.api.domain.exception.InvalidDataException;
import com.franquicias.api.domain.exception.NotFoundException;
import com.franquicias.api.infrastructure.web.dto.ErrorResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.web.reactive.function.server.ServerRequest;
import org.springframework.web.reactive.function.server.ServerResponse;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.server.ServerWebInputException;
import reactor.core.publisher.Mono;

import java.time.Instant;

final class ErrorHandler {

    private static final Logger log = LoggerFactory.getLogger(ErrorHandler.class);

    private ErrorHandler() {
    }

    static Mono<ServerResponse> toResponse(Throwable error, ServerRequest request) {
        HttpStatus status = statusOf(error);
        String message = status.is5xxServerError() ? "Error interno del servidor" : messageOf(error);
        if (status.is5xxServerError()) {
            log.error("Error no controlado en {} {}", request.method(), request.path(), error);
        }
        ErrorResponse body = new ErrorResponse(Instant.now(), status.value(), status.getReasonPhrase(), message, request.path());
        return ServerResponse.status(status).bodyValue(body);
    }

    private static HttpStatus statusOf(Throwable error) {
        if (error instanceof NotFoundException) {
            return HttpStatus.NOT_FOUND;
        }
        if (error instanceof ConflictException) {
            return HttpStatus.CONFLICT;
        }
        if (error instanceof InvalidDataException) {
            return HttpStatus.BAD_REQUEST;
        }
        // errores propios de Spring: JSON inválido (400), content-type no soportado (415), etc.
        if (error instanceof ResponseStatusException e) {
            HttpStatus status = HttpStatus.resolve(e.getStatusCode().value());
            return status != null ? status : HttpStatus.INTERNAL_SERVER_ERROR;
        }
        return HttpStatus.INTERNAL_SERVER_ERROR;
    }

    private static String messageOf(Throwable error) {
        if (error instanceof ServerWebInputException) {
            return "El cuerpo de la petición no es un JSON válido";
        }
        if (error instanceof ResponseStatusException e) {
            return e.getReason();
        }
        return error.getMessage();
    }
}
