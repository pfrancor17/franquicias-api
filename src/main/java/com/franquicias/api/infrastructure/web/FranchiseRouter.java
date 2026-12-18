package com.franquicias.api.infrastructure.web;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.reactive.function.server.RouterFunction;
import org.springframework.web.reactive.function.server.ServerResponse;

import static org.springframework.web.reactive.function.server.RouterFunctions.route;

/**
 * Endpoints funcionales (WebFlux.fn).
 */
@Configuration
public class FranchiseRouter {

    private static final String FRANCHISES = "/api/franchises";
    private static final String FRANCHISE = FRANCHISES + "/{franchiseId}";
    private static final String BRANCHES = FRANCHISE + "/branches";
    private static final String BRANCH = BRANCHES + "/{branchId}";
    private static final String PRODUCTS = BRANCH + "/products";
    private static final String PRODUCT = PRODUCTS + "/{productId}";

    @Bean
    public RouterFunction<ServerResponse> franchiseRoutes(FranchiseHandler handler) {
        return route()
                .POST(FRANCHISES, handler::createFranchise)
                .GET(FRANCHISES, handler::findAll)
                .GET(FRANCHISE, handler::findById)
                .PATCH(FRANCHISE + "/name", handler::renameFranchise)
                .GET(FRANCHISE + "/top-stock-products", handler::topStockProducts)
                .POST(BRANCHES, handler::addBranch)
                .PATCH(BRANCH + "/name", handler::renameBranch)
                .POST(PRODUCTS, handler::addProduct)
                .DELETE(PRODUCT, handler::removeProduct)
                .PATCH(PRODUCT + "/stock", handler::updateProductStock)
                .PATCH(PRODUCT + "/name", handler::renameProduct)
                .onError(Throwable.class, ErrorHandler::toResponse)
                .build();
    }
}
