package com.thdc.sems;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * Smart Employee Management System - Backend Application
 *
 * Production-ready Spring Boot application for THDC India Limited.
 * Implements Clean Architecture with modular design.
 *
 * @author SEMS Team
 * @version 1.0.0
 */
@SpringBootApplication
@EnableJpaAuditing
@EnableCaching
@EnableAsync
@EnableScheduling
public class SemsBackendApplication {

    public static void main(String[] args) {
        SpringApplication.run(SemsBackendApplication.class, args);
    }
}
