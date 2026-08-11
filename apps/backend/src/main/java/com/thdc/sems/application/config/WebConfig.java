package com.thdc.sems.application.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Web MVC configuration.
 * Adds resource handler for serving uploaded files in development mode.
 *
 * @author SEMS Team
 * @version 1.0.0
 */
@Configuration
public class WebConfig implements WebMvcConfigurer {

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        // Serve uploaded employee documents from the local uploads directory
        registry.addResourceHandler("/uploads/employee-documents/**")
            .addResourceLocations("file:uploads/employee-documents/");
    }

    @Override
    public void addCorsMappings(CorsRegistry registry) {
        // Allow CORS for local development — tighten in production
        registry.addMapping("/api/**")
            .allowedOrigins("http://localhost:5173", "http://localhost:3000")
            .allowedMethods("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS")
            .allowedHeaders("*")
            .allowCredentials(true)
            .maxAge(3600);
    }
}
