package com.mltracker.service;

import com.mltracker.dto.request.CreateExperimentRequest;
import com.mltracker.dto.request.UpdateExperimentRequest;
import com.mltracker.dto.response.ExperimentResponse;
import com.mltracker.entity.AuditLog;
import com.mltracker.entity.Experiment;
import com.mltracker.enums.ExperimentStatus;
import com.mltracker.exception.DuplicateExperimentException;
import com.mltracker.exception.ExperimentNotFoundException;
import com.mltracker.mapper.ExperimentMapper;
import com.mltracker.repository.AuditLogRepository;
import com.mltracker.repository.ExperimentRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

/**
 * Unit tests for ExperimentServiceImpl.
 *
 * Strategy:
 * - @ExtendWith(MockitoExtension.class): lightweight, no Spring context loaded
 * - All dependencies are mocked — we test ONLY the service logic
 * - @Nested classes group related tests for better readability
 * - AssertJ is used for fluent, readable assertions
 * - Each test follows the Arrange-Act-Assert (AAA) pattern
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("ExperimentService Unit Tests")
class ExperimentServiceTest {

    @Mock
    private ExperimentRepository experimentRepository;

    @Mock
    private AuditLogRepository auditLogRepository;

    @Mock
    private ExperimentMapper mapper;

    @InjectMocks
    private ExperimentServiceImpl experimentService;

    // Shared test fixtures
    private UUID testId;
    private CreateExperimentRequest validCreateRequest;
    private Experiment savedExperiment;
    private ExperimentResponse expectedResponse;

    @BeforeEach
    void setUp() {
        testId = UUID.randomUUID();

        validCreateRequest = new CreateExperimentRequest();
        validCreateRequest.setName("bert-sentiment-v1");
        validCreateRequest.setModelName("BERT");
        validCreateRequest.setModelVersion("1.0.0");
        validCreateRequest.setDatasetName("IMDB Reviews");

        savedExperiment = Experiment.builder()
                .id(testId)
                .name("bert-sentiment-v1")
                .modelName("BERT")
                .modelVersion("1.0.0")
                .datasetName("IMDB Reviews")
                .status(ExperimentStatus.CREATED)
                .createdBy("system")
                .build();

        expectedResponse = ExperimentResponse.builder()
                .id(testId)
                .name("bert-sentiment-v1")
                .modelName("BERT")
                .modelVersion("1.0.0")
                .status(ExperimentStatus.CREATED)
                .build();
    }

    // ─── CREATE ───────────────────────────────────────────────────────────────

    @Nested
    @DisplayName("createExperiment()")
    class CreateExperimentTests {

        @Test
        @DisplayName("Should create and return experiment when name is unique")
        void shouldCreateExperiment_whenNameIsUnique() {
            // Arrange
            when(experimentRepository.existsByName("bert-sentiment-v1")).thenReturn(false);
            when(mapper.toEntity(validCreateRequest)).thenReturn(savedExperiment);
            when(experimentRepository.save(any(Experiment.class))).thenReturn(savedExperiment);
            when(mapper.toResponse(savedExperiment)).thenReturn(expectedResponse);
            when(auditLogRepository.save(any(AuditLog.class))).thenReturn(null);

            // Act
            ExperimentResponse result = experimentService.createExperiment(validCreateRequest);

            // Assert
            assertThat(result).isNotNull();
            assertThat(result.getId()).isEqualTo(testId);
            assertThat(result.getName()).isEqualTo("bert-sentiment-v1");
            assertThat(result.getStatus()).isEqualTo(ExperimentStatus.CREATED);

            // Verify interactions
            verify(experimentRepository).existsByName("bert-sentiment-v1");
            verify(experimentRepository).save(any(Experiment.class));
            verify(auditLogRepository).save(any(AuditLog.class));
            verifyNoMoreInteractions(experimentRepository);
        }

        @Test
        @DisplayName("Should throw DuplicateExperimentException when name already exists")
        void shouldThrowDuplicate_whenNameAlreadyExists() {
            // Arrange
            when(experimentRepository.existsByName("bert-sentiment-v1")).thenReturn(true);

            // Act & Assert
            assertThatThrownBy(() -> experimentService.createExperiment(validCreateRequest))
                    .isInstanceOf(DuplicateExperimentException.class)
                    .hasMessageContaining("bert-sentiment-v1");

            // Verify save was never called — the exception short-circuited
            verify(experimentRepository, never()).save(any());
            verify(auditLogRepository, never()).save(any());
        }
    }

    // ─── GET ──────────────────────────────────────────────────────────────────

    @Nested
    @DisplayName("getExperiment()")
    class GetExperimentTests {

        @Test
        @DisplayName("Should return experiment when found by ID")
        void shouldReturnExperiment_whenFound() {
            // Arrange
            when(experimentRepository.findByIdWithDetails(testId))
                    .thenReturn(Optional.of(savedExperiment));
            when(mapper.toResponse(savedExperiment)).thenReturn(expectedResponse);

            // Act
            ExperimentResponse result = experimentService.getExperiment(testId);

            // Assert
            assertThat(result).isNotNull();
            assertThat(result.getId()).isEqualTo(testId);
            verify(experimentRepository).findByIdWithDetails(testId);
        }

        @Test
        @DisplayName("Should throw ExperimentNotFoundException when ID does not exist")
        void shouldThrowNotFound_whenIdDoesNotExist() {
            // Arrange
            UUID nonExistentId = UUID.randomUUID();
            when(experimentRepository.findByIdWithDetails(nonExistentId))
                    .thenReturn(Optional.empty());

            // Act & Assert
            assertThatThrownBy(() -> experimentService.getExperiment(nonExistentId))
                    .isInstanceOf(ExperimentNotFoundException.class)
                    .hasMessageContaining(nonExistentId.toString());
        }
    }

    // ─── UPDATE ───────────────────────────────────────────────────────────────

    @Nested
    @DisplayName("updateExperiment()")
    class UpdateExperimentTests {

        @Test
        @DisplayName("Should update status and return updated experiment")
        void shouldUpdateStatus_whenTransitionIsValid() {
            // Arrange
            savedExperiment.setStatus(ExperimentStatus.CREATED);
            UpdateExperimentRequest updateRequest = new UpdateExperimentRequest();
            updateRequest.setStatus(ExperimentStatus.RUNNING);
            updateRequest.setUpdatedBy("researcher@lab.com");

            ExperimentResponse updatedResponse = ExperimentResponse.builder()
                    .id(testId)
                    .status(ExperimentStatus.RUNNING)
                    .build();

            when(experimentRepository.findByIdWithDetails(testId))
                    .thenReturn(Optional.of(savedExperiment));
            when(experimentRepository.save(any(Experiment.class))).thenReturn(savedExperiment);
            when(mapper.toResponse(any(Experiment.class))).thenReturn(updatedResponse);
            when(auditLogRepository.save(any(AuditLog.class))).thenReturn(null);

            // Act
            ExperimentResponse result = experimentService.updateExperiment(testId, updateRequest);

            // Assert
            assertThat(result.getStatus()).isEqualTo(ExperimentStatus.RUNNING);
            verify(experimentRepository).save(any(Experiment.class));
            verify(auditLogRepository).save(any(AuditLog.class));
        }

        @Test
        @DisplayName("Should throw IllegalArgumentException for invalid status transition")
        void shouldThrowException_whenStatusTransitionIsInvalid() {
            // Arrange — ARCHIVED is a terminal state
            savedExperiment.setStatus(ExperimentStatus.ARCHIVED);
            UpdateExperimentRequest updateRequest = new UpdateExperimentRequest();
            updateRequest.setStatus(ExperimentStatus.RUNNING);

            when(experimentRepository.findByIdWithDetails(testId))
                    .thenReturn(Optional.of(savedExperiment));

            // Act & Assert
            assertThatThrownBy(() -> experimentService.updateExperiment(testId, updateRequest))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("Invalid status transition");

            verify(experimentRepository, never()).save(any());
        }

        @Test
        @DisplayName("Should throw ExperimentNotFoundException when updating non-existent experiment")
        void shouldThrowNotFound_whenUpdatingNonExistentExperiment() {
            // Arrange
            when(experimentRepository.findByIdWithDetails(testId))
                    .thenReturn(Optional.empty());

            // Act & Assert
            assertThatThrownBy(() -> experimentService.updateExperiment(testId, new UpdateExperimentRequest()))
                    .isInstanceOf(ExperimentNotFoundException.class);
        }
    }

    // ─── DELETE ───────────────────────────────────────────────────────────────

    @Nested
    @DisplayName("deleteExperiment()")
    class DeleteExperimentTests {

        @Test
        @DisplayName("Should delete experiment and save audit log")
        void shouldDeleteExperiment_andSaveAuditLog() {
            // Arrange
            when(experimentRepository.findById(testId))
                    .thenReturn(Optional.of(savedExperiment));
            doNothing().when(experimentRepository).delete(savedExperiment);
            when(auditLogRepository.save(any(AuditLog.class))).thenReturn(null);

            // Act
            assertThatCode(() -> experimentService.deleteExperiment(testId))
                    .doesNotThrowAnyException();

            // Assert
            verify(experimentRepository).delete(savedExperiment);
            verify(auditLogRepository).save(any(AuditLog.class));
        }

        @Test
        @DisplayName("Should throw ExperimentNotFoundException when deleting non-existent experiment")
        void shouldThrowNotFound_whenDeletingNonExistentExperiment() {
            // Arrange
            when(experimentRepository.findById(testId)).thenReturn(Optional.empty());

            // Act & Assert
            assertThatThrownBy(() -> experimentService.deleteExperiment(testId))
                    .isInstanceOf(ExperimentNotFoundException.class);

            verify(experimentRepository, never()).delete(any());
        }
    }

    // ─── AUDIT HISTORY ────────────────────────────────────────────────────────

    @Nested
    @DisplayName("getAuditHistory()")
    class AuditHistoryTests {

        @Test
        @DisplayName("Should return audit logs for existing experiment")
        void shouldReturnAuditLogs_whenExperimentExists() {
            // Arrange
            AuditLog log1 = AuditLog.builder()
                    .experimentId(testId).action("CREATED").changedBy("system").build();
            AuditLog log2 = AuditLog.builder()
                    .experimentId(testId).action("UPDATED").changedBy("researcher").build();

            when(experimentRepository.existsById(testId)).thenReturn(true);
            when(auditLogRepository.findByExperimentIdOrderByCreatedAtDesc(testId))
                    .thenReturn(List.of(log2, log1));

            // Act
            List<AuditLog> result = experimentService.getAuditHistory(testId);

            // Assert
            assertThat(result).hasSize(2);
            assertThat(result.get(0).getAction()).isEqualTo("UPDATED");
            assertThat(result.get(1).getAction()).isEqualTo("CREATED");
        }

        @Test
        @DisplayName("Should throw ExperimentNotFoundException when experiment not found")
        void shouldThrowNotFound_whenExperimentDoesNotExist() {
            // Arrange
            when(experimentRepository.existsById(testId)).thenReturn(false);

            // Act & Assert
            assertThatThrownBy(() -> experimentService.getAuditHistory(testId))
                    .isInstanceOf(ExperimentNotFoundException.class);

            verify(auditLogRepository, never()).findByExperimentIdOrderByCreatedAtDesc(any());
        }
    }
}
