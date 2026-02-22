package com.mltracker.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.mltracker.dto.request.CreateExperimentRequest;
import com.mltracker.dto.request.UpdateExperimentRequest;
import com.mltracker.dto.response.ExperimentResponse;
import com.mltracker.enums.ExperimentStatus;
import com.mltracker.exception.DuplicateExperimentException;
import com.mltracker.exception.ExperimentNotFoundException;
import com.mltracker.exception.GlobalExceptionHandler;
import com.mltracker.service.ExperimentService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultHandlers.print;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Web layer unit tests for ExperimentController.
 *
 * @WebMvcTest: loads ONLY the web layer (controller, filters, exception handlers).
 * Does NOT load services, repositories, or the full application context.
 * This makes tests fast and focused on HTTP behavior.
 *
 * @MockBean: replaces the real ExperimentService with a Mockito mock.
 * We define what it returns, so we control test scenarios independently.
 *
 * Tests verify:
 * - Correct HTTP status codes
 * - Correct response body structure
 * - Input validation behavior
 * - Error response format from GlobalExceptionHandler
 */
@WebMvcTest(ExperimentController.class)
@Import(GlobalExceptionHandler.class)
@DisplayName("ExperimentController Web Layer Tests")
class ExperimentControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private ExperimentService experimentService;

    private UUID testId;
    private ExperimentResponse sampleResponse;

    @BeforeEach
    void setUp() {
        testId = UUID.randomUUID();
        sampleResponse = ExperimentResponse.builder()
                .id(testId)
                .name("bert-sentiment-v1")
                .modelName("BERT")
                .modelVersion("1.0.0")
                .datasetName("IMDB Reviews")
                .status(ExperimentStatus.CREATED)
                .hyperparameters(Map.of("learning_rate", "0.001"))
                .evaluationMetrics(Map.of("accuracy", 0.95))
                .build();
    }

    // ─── POST /api/v1/experiments ─────────────────────────────────────────────

    @Nested
    @DisplayName("POST /api/v1/experiments")
    class CreateExperimentEndpointTests {

        @Test
        @DisplayName("Should return 201 with response body for valid request")
        void shouldReturn201_forValidRequest() throws Exception {
            CreateExperimentRequest request = buildValidCreateRequest();
            when(experimentService.createExperiment(any())).thenReturn(sampleResponse);

            mockMvc.perform(post("/api/v1/experiments")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andDo(print())
                    .andExpect(status().isCreated())
                    .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                    .andExpect(jsonPath("$.id").value(testId.toString()))
                    .andExpect(jsonPath("$.name").value("bert-sentiment-v1"))
                    .andExpect(jsonPath("$.status").value("CREATED"))
                    .andExpect(jsonPath("$.modelName").value("BERT"));
        }

        @Test
        @DisplayName("Should return 400 with field errors when name is blank")
        void shouldReturn400_whenNameIsBlank() throws Exception {
            CreateExperimentRequest request = buildValidCreateRequest();
            request.setName(""); // Violates @NotBlank

            mockMvc.perform(post("/api/v1/experiments")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.error").value("Validation Failed"))
                    .andExpect(jsonPath("$.fieldErrors.name").exists());

            verify(experimentService, never()).createExperiment(any());
        }

        @Test
        @DisplayName("Should return 400 when model version doesn't match semver pattern")
        void shouldReturn400_whenModelVersionInvalid() throws Exception {
            CreateExperimentRequest request = buildValidCreateRequest();
            request.setModelVersion("v1.0-beta"); // Violates @Pattern

            mockMvc.perform(post("/api/v1/experiments")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.fieldErrors.modelVersion").exists());
        }

        @Test
        @DisplayName("Should return 409 when experiment name already exists")
        void shouldReturn409_whenNameAlreadyExists() throws Exception {
            CreateExperimentRequest request = buildValidCreateRequest();
            when(experimentService.createExperiment(any()))
                    .thenThrow(new DuplicateExperimentException("Experiment with name 'bert-sentiment-v1' already exists"));

            mockMvc.perform(post("/api/v1/experiments")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isConflict())
                    .andExpect(jsonPath("$.error").value("Conflict"))
                    .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("bert-sentiment-v1")));
        }
    }

    // ─── GET /api/v1/experiments/{id} ─────────────────────────────────────────

    @Nested
    @DisplayName("GET /api/v1/experiments/{id}")
    class GetExperimentEndpointTests {

        @Test
        @DisplayName("Should return 200 with experiment when found")
        void shouldReturn200_whenExperimentFound() throws Exception {
            when(experimentService.getExperiment(testId)).thenReturn(sampleResponse);

            mockMvc.perform(get("/api/v1/experiments/{id}", testId))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.id").value(testId.toString()))
                    .andExpect(jsonPath("$.hyperparameters.learning_rate").value("0.001"))
                    .andExpect(jsonPath("$.evaluationMetrics.accuracy").value(0.95));
        }

        @Test
        @DisplayName("Should return 404 when experiment not found")
        void shouldReturn404_whenExperimentNotFound() throws Exception {
            when(experimentService.getExperiment(testId))
                    .thenThrow(new ExperimentNotFoundException("Experiment not found with id: " + testId));

            mockMvc.perform(get("/api/v1/experiments/{id}", testId))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.status").value(404))
                    .andExpect(jsonPath("$.error").value("Not Found"));
        }

        @Test
        @DisplayName("Should return 400 when ID is not a valid UUID")
        void shouldReturn400_whenIdIsInvalidUUID() throws Exception {
            mockMvc.perform(get("/api/v1/experiments/not-a-uuid"))
                    .andExpect(status().isBadRequest());
        }
    }

    // ─── GET /api/v1/experiments ──────────────────────────────────────────────

    @Nested
    @DisplayName("GET /api/v1/experiments")
    class GetAllExperimentsEndpointTests {

        @Test
        @DisplayName("Should return 200 with list of experiments")
        void shouldReturn200_withExperimentList() throws Exception {
            when(experimentService.getAllExperiments()).thenReturn(List.of(sampleResponse));

            mockMvc.perform(get("/api/v1/experiments"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$").isArray())
                    .andExpect(jsonPath("$[0].name").value("bert-sentiment-v1"));
        }

        @Test
        @DisplayName("Should call filterExperiments when query params provided")
        void shouldCallFilter_whenQueryParamsProvided() throws Exception {
            when(experimentService.filterExperiments("BERT", ExperimentStatus.COMPLETED))
                    .thenReturn(List.of(sampleResponse));

            mockMvc.perform(get("/api/v1/experiments")
                            .param("modelName", "BERT")
                            .param("status", "COMPLETED"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$").isArray());

            verify(experimentService).filterExperiments("BERT", ExperimentStatus.COMPLETED);
            verify(experimentService, never()).getAllExperiments();
        }
    }

    // ─── PUT /api/v1/experiments/{id} ─────────────────────────────────────────

    @Nested
    @DisplayName("PUT /api/v1/experiments/{id}")
    class UpdateExperimentEndpointTests {

        @Test
        @DisplayName("Should return 200 with updated experiment")
        void shouldReturn200_withUpdatedExperiment() throws Exception {
            UpdateExperimentRequest request = new UpdateExperimentRequest();
            request.setStatus(ExperimentStatus.RUNNING);

            ExperimentResponse updated = ExperimentResponse.builder()
                    .id(testId)
                    .name("bert-sentiment-v1")
                    .status(ExperimentStatus.RUNNING)
                    .build();

            when(experimentService.updateExperiment(eq(testId), any())).thenReturn(updated);

            mockMvc.perform(put("/api/v1/experiments/{id}", testId)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.status").value("RUNNING"));
        }
    }

    // ─── DELETE /api/v1/experiments/{id} ──────────────────────────────────────

    @Nested
    @DisplayName("DELETE /api/v1/experiments/{id}")
    class DeleteExperimentEndpointTests {

        @Test
        @DisplayName("Should return 204 No Content on successful deletion")
        void shouldReturn204_onSuccessfulDeletion() throws Exception {
            doNothing().when(experimentService).deleteExperiment(testId);

            mockMvc.perform(delete("/api/v1/experiments/{id}", testId))
                    .andExpect(status().isNoContent());

            verify(experimentService).deleteExperiment(testId);
        }

        @Test
        @DisplayName("Should return 404 when deleting non-existent experiment")
        void shouldReturn404_whenDeletingNonExistentExperiment() throws Exception {
            doThrow(new ExperimentNotFoundException("Not found"))
                    .when(experimentService).deleteExperiment(testId);

            mockMvc.perform(delete("/api/v1/experiments/{id}", testId))
                    .andExpect(status().isNotFound());
        }
    }

    // ─── Helpers ──────────────────────────────────────────────────────────────

    private CreateExperimentRequest buildValidCreateRequest() {
        CreateExperimentRequest request = new CreateExperimentRequest();
        request.setName("bert-sentiment-v1");
        request.setModelName("BERT");
        request.setModelVersion("1.0.0");
        request.setDatasetName("IMDB Reviews");
        request.setHyperparameters(Map.of("learning_rate", "0.001", "batch_size", "32"));
        request.setEvaluationMetrics(Map.of("accuracy", 0.95, "loss", 0.12));
        return request;
    }
}
