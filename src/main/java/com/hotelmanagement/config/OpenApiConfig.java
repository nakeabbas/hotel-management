package com.hotelmanagement.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * OpenAPI metadata and the bearer-token scheme Swagger UI needs to call secured endpoints.
 * <p>
 * No {@code GroupedOpenApi} bean on purpose: a group changes the document URL, and if springdoc's
 * generated {@code swagger-initializer.js} still points at oauth/other defaults the UI silently shows
 * the built-in demo instead of this API. Without groups the UI loads {@code /v3/api-docs} directly.
 */
@Configuration
public class OpenApiConfig {

    private static final String BEARER = "bearerAuth";

    @Bean
    OpenAPI hotelOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("Hotel Management API")
                        .version("v1")
                        .description("Rooms, guests, reservations, housekeeping and billing."))
                .addSecurityItem(new SecurityRequirement().addList(BEARER))
                .components(new Components().addSecuritySchemes(BEARER, new SecurityScheme()
                        .type(SecurityScheme.Type.HTTP)
                        .scheme("bearer")
                        .bearerFormat("JWT")));
    }
}
