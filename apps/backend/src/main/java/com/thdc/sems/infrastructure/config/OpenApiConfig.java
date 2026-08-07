package com.thdc.sems.infrastructure.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.servers.Server;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

/**
 * OpenAPI/Swagger configuration for API documentation.
 *
 * @author SEMS Team
 * @version 1.0.0
 */
@Configuration
public class OpenApiConfig {

    @Value("${server.port:8080}")
    private String serverPort;

    @Bean
    public OpenAPI semsOpenAPI() {
        final String securitySchemeName = "bearerAuth";

        return new OpenAPI()
            .info(apiInfo())
            .servers(List.of(
                new Server().url("http://localhost:" + serverPort).description("Development Server"),
                new Server().url("https://api.sems.thdc.co.in").description("Production Server")
            ))
            .addSecurityItem(new SecurityRequirement().addList(securitySchemeName))
            .components(new Components()
                .addSecuritySchemes(securitySchemeName, securityScheme())
            );
    }

    private Info apiInfo() {
        return new Info()
            .title("SEMS - Smart Employee Management System API")
            .description("""
                Enterprise-grade Employee Management System API for THDC India Limited.

                ## Features
                - Employee Management
                - Attendance Tracking (Biometric & Face Recognition)
                - Leave Management
                - Role-Based Access Control (RBAC)
                - Audit Logging
                - Notification System

                ## Authentication
                This API uses JWT Bearer token authentication. To authorize:
                1. Obtain a token via `/api/v1/auth/login`
                2. Click the 'Authorize' button below
                3. Enter your token in the format: `Bearer <your-token>`
                """)
            .version("1.0.0")
            .contact(new Contact()
                .name("SEMS Support Team")
                .email("support@thdc.co.in")
                .url("https://thdc.co.in"))
            .license(new License()
                .name("THDC India Limited")
                .url("https://thdc.co.in/license"));
    }

    private SecurityScheme securityScheme() {
        return new SecurityScheme()
            .name("bearerAuth")
            .type(SecurityScheme.Type.HTTP)
            .scheme("bearer")
            .bearerFormat("JWT")
            .description("JWT Authorization header using the Bearer scheme. Example: \"Bearer {token}\"");
    }
}
