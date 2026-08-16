package com.thdc.sems.domain.face.service.impl;

import com.thdc.sems.application.dto.response.FaceStatusResponse;
import com.thdc.sems.application.dto.response.FaceVerifyResponse;
import com.thdc.sems.domain.common.exception.BusinessRuleViolationException;
import com.thdc.sems.domain.common.exception.EntityNotFoundException;
import com.thdc.sems.domain.common.exception.FaceRecognitionException;
import com.thdc.sems.domain.employee.model.Employee;
import com.thdc.sems.domain.employee.repository.EmployeeRepository;
import com.thdc.sems.domain.face.model.FaceEmbedding;
import com.thdc.sems.domain.face.model.FaceProfile;
import com.thdc.sems.domain.face.repository.FaceEmbeddingRepository;
import com.thdc.sems.domain.face.repository.FaceProfileRepository;
import com.thdc.sems.infrastructure.client.FaceClient;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * Unit tests for FaceRecognitionServiceImpl.
 *
 * @author SEMS Team
 * @version 1.0.0
 */
@ExtendWith(MockitoExtension.class)
class FaceRecognitionServiceImplTest {

    @Mock private FaceClient faceClient;
    @Mock private EmployeeRepository employeeRepository;
    @Mock private FaceProfileRepository faceProfileRepository;
    @Mock private FaceEmbeddingRepository faceEmbeddingRepository;

    @InjectMocks private FaceRecognitionServiceImpl service;

    private Employee testEmployee;

    @BeforeEach
    void setUp() {
        testEmployee = Employee.builder()
                .id(10L)
                .employeeCode("EMP001")
                .firstName("John")
                .lastName("Doe")
                .faceRegistered(false)
                .build();
    }

    // ---- getFaceStatus ----

    @Test
    @DisplayName("getFaceStatus — employee not found throws")
    void getFaceStatus_employeeNotFound() {
        when(employeeRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.getFaceStatus(99L))
                .isInstanceOf(EntityNotFoundException.class);
    }

    @Test
    @DisplayName("getFaceStatus — employee found, no profile → faceRegistered=false")
    void getFaceStatus_noProfile() {
        when(employeeRepository.findById(10L)).thenReturn(Optional.of(testEmployee));
        when(faceProfileRepository.findByEmployeeId(10L)).thenReturn(Optional.empty());

        FaceStatusResponse response = service.getFaceStatus(10L);

        assertThat(response.getEmployeeId()).isEqualTo(10L);
        assertThat(response.getFaceRegistered()).isFalse();
        assertThat(response.getPersonId()).isNull();
    }

    @Test
    @DisplayName("getFaceStatus — employee with active profile")
    void getFaceStatus_withProfile() {
        testEmployee.setFaceRegistered(true);
        FaceProfile profile = FaceProfile.builder()
                .employeeId(10L)
                .personId("EMP-EMP001")
                .status(FaceProfile.FaceProfileStatus.ACTIVE)
                .embeddingDim(512)
                .enrolledAt(LocalDateTime.now())
                .build();

        when(employeeRepository.findById(10L)).thenReturn(Optional.of(testEmployee));
        when(faceProfileRepository.findByEmployeeId(10L)).thenReturn(Optional.of(profile));

        FaceStatusResponse response = service.getFaceStatus(10L);

        assertThat(response.getFaceRegistered()).isTrue();
        assertThat(response.getPersonId()).isEqualTo("EMP-EMP001");
        assertThat(response.getEmbeddingDim()).isEqualTo(512);
    }

    // ---- enrollFace ----

    @Test
    @DisplayName("enrollFace — success flow persists profile + embedding + updates employee")
    void enrollFace_success() {
        when(employeeRepository.findById(10L)).thenReturn(Optional.of(testEmployee));

        FaceClient.RegisterResult registerResult = new FaceClient.RegisterResult(
                "EMP-EMP001", true, 512, null, null);
        when(faceClient.registerFace(eq("EMP-EMP001"), any(byte[].class))).thenReturn(registerResult);

        float[] embedding = new float[512];
        FaceClient.FaceRecord faceRecord = new FaceClient.FaceRecord(
                "EMP-EMP001", null, null, null, embedding);
        when(faceClient.getFace("EMP-EMP001", true)).thenReturn(faceRecord);
        when(faceProfileRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(faceEmbeddingRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(employeeRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        FaceStatusResponse response = service.enrollFace(10L, new byte[]{1, 2, 3}, "ENROLLMENT");

        // Verify FaceProfile saved
        ArgumentCaptor<FaceProfile> profileCaptor = ArgumentCaptor.forClass(FaceProfile.class);
        verify(faceProfileRepository).save(profileCaptor.capture());
        assertThat(profileCaptor.getValue().getPersonId()).isEqualTo("EMP-EMP001");
        assertThat(profileCaptor.getValue().getEmbedding()).hasSize(512);

        // Verify FaceEmbedding saved
        ArgumentCaptor<FaceEmbedding> embeddingCaptor = ArgumentCaptor.forClass(FaceEmbedding.class);
        verify(faceEmbeddingRepository).save(embeddingCaptor.capture());
        assertThat(embeddingCaptor.getValue().getEmployeeId()).isEqualTo(10L);

        // Verify employee updated
        assertThat(testEmployee.getFaceRegistered()).isTrue();
        assertThat(testEmployee.getFaceRegisteredAt()).isNotNull();
        verify(employeeRepository).save(testEmployee);
    }

    @Test
    @DisplayName("enrollFace — already registered throws BusinessRuleViolationException")
    void enrollFace_alreadyRegistered() {
        testEmployee.setFaceRegistered(true);
        when(employeeRepository.findById(10L)).thenReturn(Optional.of(testEmployee));

        assertThatThrownBy(() -> service.enrollFace(10L, new byte[]{1, 2}, null))
                .isInstanceOf(BusinessRuleViolationException.class)
                .hasMessageContaining("already has a face registered");
    }

    @Test
    @DisplayName("enrollFace — AI service returns no embedding throws")
    void enrollFace_noEmbedding() {
        when(employeeRepository.findById(10L)).thenReturn(Optional.of(testEmployee));
        when(faceClient.registerFace(eq("EMP-EMP001"), any(byte[].class)))
                .thenReturn(new FaceClient.RegisterResult("EMP-EMP001", true, 0, null, null));
        when(faceClient.getFace("EMP-EMP001", true))
                .thenReturn(new FaceClient.FaceRecord("EMP-EMP001", null, null, null, null));

        assertThatThrownBy(() -> service.enrollFace(10L, new byte[]{1, 2}, null))
                .isInstanceOf(FaceRecognitionException.class)
                .hasMessageContaining("no embedding");
    }

    // ---- deleteFaceRegistration ----

    @Test
    @DisplayName("deleteFaceRegistration — success: removes AI record, profile, clears employee")
    void deleteFaceRegistration_success() {
        testEmployee.setFaceRegistered(true);
        testEmployee.setFaceEmbeddingId("EMP-EMP001");
        when(employeeRepository.findById(10L)).thenReturn(Optional.of(testEmployee));
        doNothing().when(faceClient).deleteFace("EMP-EMP001");

        FaceProfile profile = FaceProfile.builder()
                .employeeId(10L).personId("EMP-EMP001").build();
        when(faceProfileRepository.findByPersonId("EMP-EMP001")).thenReturn(Optional.of(profile));
        when(employeeRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        service.deleteFaceRegistration(10L);

        verify(faceClient).deleteFace("EMP-EMP001");
        verify(faceProfileRepository).delete(profile);
        assertThat(testEmployee.getFaceRegistered()).isFalse();
        assertThat(testEmployee.getFaceEmbeddingId()).isNull();
    }

    @Test
    @DisplayName("deleteFaceRegistration — not registered throws")
    void deleteFaceRegistration_notRegistered() {
        when(employeeRepository.findById(10L)).thenReturn(Optional.of(testEmployee));

        assertThatThrownBy(() -> service.deleteFaceRegistration(10L))
                .isInstanceOf(BusinessRuleViolationException.class)
                .hasMessageContaining("has no face registered");
    }

    @Test
    @DisplayName("deleteFaceRegistration — AI client failure does not block local cleanup")
    void deleteFaceRegistration_aiClientFailure() {
        testEmployee.setFaceRegistered(true);
        testEmployee.setFaceEmbeddingId("EMP-EMP001");
        when(employeeRepository.findById(10L)).thenReturn(Optional.of(testEmployee));
        doThrow(new FaceRecognitionException("down")).when(faceClient).deleteFace("EMP-EMP001");

        FaceProfile profile = FaceProfile.builder()
                .employeeId(10L).personId("EMP-EMP001").build();
        when(faceProfileRepository.findByPersonId("EMP-EMP001")).thenReturn(Optional.of(profile));
        when(employeeRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        // Should NOT throw — AI failure is logged, not propagated
        service.deleteFaceRegistration(10L);

        verify(faceProfileRepository).delete(profile);
        assertThat(testEmployee.getFaceRegistered()).isFalse();
    }

    // ---- matchFace ----

    @Test
    @DisplayName("matchFace — delegates to FaceClient and maps result")
    void matchFace_success() {
        FaceClient.MatchCandidate candidate = new FaceClient.MatchCandidate("EMP-EMP001", 0.95);
        FaceClient.MatchResult clientResult = new FaceClient.MatchResult(
                true, 0.5, candidate, List.of(candidate));
        when(faceClient.matchFace(any(byte[].class), eq(0.5), eq(5))).thenReturn(clientResult);

        FaceVerifyResponse response = service.matchFace(new byte[]{1}, 0.5);

        assertThat(response.getMatched()).isTrue();
        assertThat(response.getMatchedPersonId()).isEqualTo("EMP-EMP001");
        assertThat(response.getMatchScore()).isEqualTo(0.95);
        assertThat(response.getCandidates()).hasSize(1);
    }

    @Test
    @DisplayName("matchFace — no match returns null personId")
    void matchFace_noMatch() {
        FaceClient.MatchResult clientResult = new FaceClient.MatchResult(
                false, 0.7, null, List.of());
        when(faceClient.matchFace(any(byte[].class), isNull(), eq(5))).thenReturn(clientResult);

        FaceVerifyResponse response = service.matchFace(new byte[]{1}, null);

        assertThat(response.getMatched()).isFalse();
        assertThat(response.getMatchedPersonId()).isNull();
        assertThat(response.getMatchScore()).isNull();
    }
}


