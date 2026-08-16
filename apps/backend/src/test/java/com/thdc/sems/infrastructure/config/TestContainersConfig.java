package com.thdc.sems.infrastructure.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

@Configuration
public class TestContainersConfig {

    @DynamicPropertySource
    static void configureProperties(DynamicPropertyRegistry registry) {
        // Use the existing PostgreSQL from docker-compose (host.docker.internal:5432)
        // This avoids the Docker-in-Docker issue on Windows
        registry.add("spring.datasource.url", () -> "jdbc:postgresql://host.docker.internal:5432/sems_db");
        registry.add("spring.datasource.username", () -> "sems_user");
        registry.add("spring.datasource.password", () -> "sems_password");
        registry.add("spring.jpa.hibernate.ddl-auto", () -> "create-drop");
        registry.add("spring.flyway.enabled", () -> "false");
    }
}