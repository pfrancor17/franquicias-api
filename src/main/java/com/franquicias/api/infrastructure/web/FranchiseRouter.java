package com.franquicias.api.infrastructure.web;

import com.franquicias.api.domain.model.Branch;
import com.franquicias.api.domain.model.BranchTopProduct;
import com.franquicias.api.domain.model.Franchise;
import com.franquicias.api.domain.model.Product;
import com.franquicias.api.infrastructure.web.dto.ErrorResponse;
import com.franquicias.api.infrastructure.web.dto.NameRequest;
import com.franquicias.api.infrastructure.web.dto.ProductRequest;
import com.franquicias.api.infrastructure.web.dto.StockRequest;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.enums.ParameterIn;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.parameters.RequestBody;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import org.springdoc.core.annotations.RouterOperation;
import org.springdoc.core.annotations.RouterOperations;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.reactive.function.server.RouterFunction;
import org.springframework.web.reactive.function.server.ServerResponse;

import static org.springframework.web.reactive.function.server.RouterFunctions.route;

@Configuration
public class FranchiseRouter {

    private static final String FRANCHISES = "/api/franchises";
    private static final String FRANCHISE = FRANCHISES + "/{franchiseId}";
    private static final String BRANCHES = FRANCHISE + "/branches";
    private static final String BRANCH = BRANCHES + "/{branchId}";
    private static final String PRODUCTS = BRANCH + "/products";
    private static final String PRODUCT = PRODUCTS + "/{productId}";

    private static final String TAG_FRANCHISES = "Franquicias";
    private static final String TAG_BRANCHES = "Sucursales";
    private static final String TAG_PRODUCTS = "Productos";

    @Bean
    @RouterOperations({
            @RouterOperation(path = FRANCHISES, method = RequestMethod.POST, beanClass = FranchiseHandler.class,
                    beanMethod = "createFranchise", operation = @Operation(operationId = "createFranchise",
                    summary = "Crear franquicia", tags = TAG_FRANCHISES,
                    requestBody = @RequestBody(required = true, content = @Content(schema = @Schema(implementation = NameRequest.class))),
                    responses = {
                            @ApiResponse(responseCode = "201", content = @Content(schema = @Schema(implementation = Franchise.class))),
                            @ApiResponse(responseCode = "400", content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
                            @ApiResponse(responseCode = "409", content = @Content(schema = @Schema(implementation = ErrorResponse.class)))})),
            @RouterOperation(path = FRANCHISES, method = RequestMethod.GET, beanClass = FranchiseHandler.class,
                    beanMethod = "findAll", operation = @Operation(operationId = "findAllFranchises",
                    summary = "Listar franquicias", tags = TAG_FRANCHISES,
                    responses = @ApiResponse(responseCode = "200",
                            content = @Content(array = @ArraySchema(schema = @Schema(implementation = Franchise.class)))))),
            @RouterOperation(path = FRANCHISE, method = RequestMethod.GET, beanClass = FranchiseHandler.class,
                    beanMethod = "findById", operation = @Operation(operationId = "findFranchise",
                    summary = "Consultar una franquicia", tags = TAG_FRANCHISES,
                    parameters = @Parameter(in = ParameterIn.PATH, name = "franchiseId"),
                    responses = {
                            @ApiResponse(responseCode = "200", content = @Content(schema = @Schema(implementation = Franchise.class))),
                            @ApiResponse(responseCode = "404", content = @Content(schema = @Schema(implementation = ErrorResponse.class)))})),
            @RouterOperation(path = FRANCHISE + "/name", method = RequestMethod.PATCH, beanClass = FranchiseHandler.class,
                    beanMethod = "renameFranchise", operation = @Operation(operationId = "renameFranchise",
                    summary = "Cambiar el nombre de una franquicia", tags = TAG_FRANCHISES,
                    parameters = @Parameter(in = ParameterIn.PATH, name = "franchiseId"),
                    requestBody = @RequestBody(required = true, content = @Content(schema = @Schema(implementation = NameRequest.class))),
                    responses = {
                            @ApiResponse(responseCode = "200", content = @Content(schema = @Schema(implementation = Franchise.class))),
                            @ApiResponse(responseCode = "404", content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
                            @ApiResponse(responseCode = "409", content = @Content(schema = @Schema(implementation = ErrorResponse.class)))})),
            @RouterOperation(path = FRANCHISE + "/top-stock-products", method = RequestMethod.GET, beanClass = FranchiseHandler.class,
                    beanMethod = "topStockProducts", operation = @Operation(operationId = "topStockProducts",
                    summary = "Producto con más stock de cada sucursal", tags = TAG_FRANCHISES,
                    parameters = @Parameter(in = ParameterIn.PATH, name = "franchiseId"),
                    responses = {
                            @ApiResponse(responseCode = "200",
                                    content = @Content(array = @ArraySchema(schema = @Schema(implementation = BranchTopProduct.class)))),
                            @ApiResponse(responseCode = "404", content = @Content(schema = @Schema(implementation = ErrorResponse.class)))})),
            @RouterOperation(path = BRANCHES, method = RequestMethod.POST, beanClass = FranchiseHandler.class,
                    beanMethod = "addBranch", operation = @Operation(operationId = "addBranch",
                    summary = "Agregar sucursal a una franquicia", tags = TAG_BRANCHES,
                    parameters = @Parameter(in = ParameterIn.PATH, name = "franchiseId"),
                    requestBody = @RequestBody(required = true, content = @Content(schema = @Schema(implementation = NameRequest.class))),
                    responses = {
                            @ApiResponse(responseCode = "201", content = @Content(schema = @Schema(implementation = Branch.class))),
                            @ApiResponse(responseCode = "404", content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
                            @ApiResponse(responseCode = "409", content = @Content(schema = @Schema(implementation = ErrorResponse.class)))})),
            @RouterOperation(path = BRANCH + "/name", method = RequestMethod.PATCH, beanClass = FranchiseHandler.class,
                    beanMethod = "renameBranch", operation = @Operation(operationId = "renameBranch",
                    summary = "Cambiar el nombre de una sucursal", tags = TAG_BRANCHES,
                    parameters = {@Parameter(in = ParameterIn.PATH, name = "franchiseId"),
                            @Parameter(in = ParameterIn.PATH, name = "branchId")},
                    requestBody = @RequestBody(required = true, content = @Content(schema = @Schema(implementation = NameRequest.class))),
                    responses = {
                            @ApiResponse(responseCode = "200", content = @Content(schema = @Schema(implementation = Branch.class))),
                            @ApiResponse(responseCode = "404", content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
                            @ApiResponse(responseCode = "409", content = @Content(schema = @Schema(implementation = ErrorResponse.class)))})),
            @RouterOperation(path = PRODUCTS, method = RequestMethod.POST, beanClass = FranchiseHandler.class,
                    beanMethod = "addProduct", operation = @Operation(operationId = "addProduct",
                    summary = "Agregar producto a una sucursal", tags = TAG_PRODUCTS,
                    parameters = {@Parameter(in = ParameterIn.PATH, name = "franchiseId"),
                            @Parameter(in = ParameterIn.PATH, name = "branchId")},
                    requestBody = @RequestBody(required = true, content = @Content(schema = @Schema(implementation = ProductRequest.class))),
                    responses = {
                            @ApiResponse(responseCode = "201", content = @Content(schema = @Schema(implementation = Product.class))),
                            @ApiResponse(responseCode = "400", content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
                            @ApiResponse(responseCode = "404", content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
                            @ApiResponse(responseCode = "409", content = @Content(schema = @Schema(implementation = ErrorResponse.class)))})),
            @RouterOperation(path = PRODUCT, method = RequestMethod.DELETE, beanClass = FranchiseHandler.class,
                    beanMethod = "removeProduct", operation = @Operation(operationId = "removeProduct",
                    summary = "Eliminar producto de una sucursal", tags = TAG_PRODUCTS,
                    parameters = {@Parameter(in = ParameterIn.PATH, name = "franchiseId"),
                            @Parameter(in = ParameterIn.PATH, name = "branchId"),
                            @Parameter(in = ParameterIn.PATH, name = "productId")},
                    responses = {
                            @ApiResponse(responseCode = "204"),
                            @ApiResponse(responseCode = "404", content = @Content(schema = @Schema(implementation = ErrorResponse.class)))})),
            @RouterOperation(path = PRODUCT + "/stock", method = RequestMethod.PATCH, beanClass = FranchiseHandler.class,
                    beanMethod = "updateProductStock", operation = @Operation(operationId = "updateProductStock",
                    summary = "Modificar el stock de un producto", tags = TAG_PRODUCTS,
                    parameters = {@Parameter(in = ParameterIn.PATH, name = "franchiseId"),
                            @Parameter(in = ParameterIn.PATH, name = "branchId"),
                            @Parameter(in = ParameterIn.PATH, name = "productId")},
                    requestBody = @RequestBody(required = true, content = @Content(schema = @Schema(implementation = StockRequest.class))),
                    responses = {
                            @ApiResponse(responseCode = "200", content = @Content(schema = @Schema(implementation = Product.class))),
                            @ApiResponse(responseCode = "400", content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
                            @ApiResponse(responseCode = "404", content = @Content(schema = @Schema(implementation = ErrorResponse.class)))})),
            @RouterOperation(path = PRODUCT + "/name", method = RequestMethod.PATCH, beanClass = FranchiseHandler.class,
                    beanMethod = "renameProduct", operation = @Operation(operationId = "renameProduct",
                    summary = "Cambiar el nombre de un producto", tags = TAG_PRODUCTS,
                    parameters = {@Parameter(in = ParameterIn.PATH, name = "franchiseId"),
                            @Parameter(in = ParameterIn.PATH, name = "branchId"),
                            @Parameter(in = ParameterIn.PATH, name = "productId")},
                    requestBody = @RequestBody(required = true, content = @Content(schema = @Schema(implementation = NameRequest.class))),
                    responses = {
                            @ApiResponse(responseCode = "200", content = @Content(schema = @Schema(implementation = Product.class))),
                            @ApiResponse(responseCode = "404", content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
                            @ApiResponse(responseCode = "409", content = @Content(schema = @Schema(implementation = ErrorResponse.class)))}))
    })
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
