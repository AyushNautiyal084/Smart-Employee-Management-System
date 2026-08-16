package com.thdc.sems.application.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.thdc.sems.application.dto.request.EmployeeCreateRequest;
import com.thdc.sems.infrastructure.config.TestContainersConfig;
import com.thdc.sems.infrastructure.config.TestJacksonConfig;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Integration tests for EmployeeController.
 *
 * @author SEMS Team
 * @version 1.0.0
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import({TestContainersConfig.class, TestJacksonConfig.class})
@ActiveProfiles("test")
class EmployeeControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    @DisplayName("Should return 401 without authentication")
    void getAllEmployees_Unauthorized() throws Exception {
        mockMvc.perform(get("/api/v1/employees")
                .contentType(MediaType.APPLICATION_JSON))
            .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("Should return 403 without required role")
    @WithMockUser(username = "user", roles = {"EMPLOYEE"})
    void createEmployee_Forbidden() throws Exception {
        EmployeeCreateRequest request = EmployeeCreateRequest.builder()
            .employeeCode("EMP0001")
            .firstName("John")
            .lastName("Doe")
            .email("john.doe@thdc.co.in")
            .gender("MALE")
            .dateOfJoining(LocalDate.now())
            .build();

        mockMvc.perform(post("/api/v1/employees")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("Should access actuator endpoint without authentication")
    void actuatorHealth_Anonymous() throws Exception {
        mockMvc.perform(get("/api/actuator/health")
                .contentType(MediaType.APPLICATION_JSON))
            .andExpect(status().isOk());
    }
}
