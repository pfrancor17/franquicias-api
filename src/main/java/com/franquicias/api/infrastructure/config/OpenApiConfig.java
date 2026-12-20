package com.franquicias.api.infrastructure.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springdoc.core.utils.SpringDocUtils;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    static {
        // los handlers devuelven ServerResponse; no tiene sentido mostrarlo como esquema
        SpringDocUtils.getConfig().addResponseTypeToIgnore(org.springframework.web.reactive.function.server.ServerResponse.class);
    }

    @Bean
    public OpenAPI franchisesOpenApi() {
        return new OpenAPI().info(new Info()
                .title("API de Franquicias")
                .description("Franquicias, sucursales y productos con su stock")
                .version("1.2.1"));
    }
}
