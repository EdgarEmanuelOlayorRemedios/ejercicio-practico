package com.transport.driver.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {
    @Bean
    public OpenAPI driverOpenAPI() {

        String securityScheme = "bearerAuth";

        return new OpenAPI()
                .info(new Info()
                        .title("Driver Service API")
                        .description(
                                "Microservicio para la gestión de conductores"
                        )
                        .version("1.0.0"))
                .addSecurityItem(
                        new SecurityRequirement()
                                .addList(securityScheme)
                )
                .components(new Components()
                        .addSecuritySchemes(
                                securityScheme,
                                new SecurityScheme()
                                        .type(SecurityScheme.Type.HTTP)
                                        .scheme("bearer")
                                        .bearerFormat("JWT")
                        ));
    }
}
