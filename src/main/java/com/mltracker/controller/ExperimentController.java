package com.mltracker.controller;

import com.mltracker.dto.request.CreateExperimentRequest;
import com.mltracker.dto.request.UpdateExperimentRequest;
import com.mltracker.dto.response.ExperimentResponse;
import com.mltracker.entity.AuditLog;
import com.mltracker.enums.ExperimentStatus;
import com.mltracker.service.ExperimentService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

/**
 * REST controller for experiment lifecycle management.
 *
 * Design decisions:
 *
 * 1. /api/v1/ prefix: API versioning in the URL allows introducing breaking
 *    changes in /v2/ without affecting existing /v1/ consumers.
 *
 * 2. @Valid on request bodies: triggers Bean Validation. If validation fails,
 *    Spring throws MethodArgumentNotValidException, handled by GlobalExceptionHandler.
 *
 * 3. Controller is kept thin: no business logic here. It only handles HTTP concerns
 *    (parsing input, choosing response status, returning output).
 *
 * 4. Consistent HTTP status codes:
 *    POST → 201 Created (resource was created)
 *    GET  → 200 OK
 *    PUT  → 200 OK (returning updated resource)
 *    DELETE → 204 No Content (success, nothing to return)
 */
@RestController
@RequestMapping("/api/v1/experiments")
@RequiredArgsConstructor
@Slf4j
public class ExperimentController {

    private final ExperimentService experimentService;

    /**
     * POST /api/v1/experiments
     * Register a new ML experiment.
     */
    @PostMapping
    public ResponseEntity<ExperimentResponse> createExperiment(
            @Valid @RequestBody CreateExperimentRequest request) {
        log.info("POST /api/v1/experiments - Creating experiment: '{}'", request.getName());
        ExperimentResponse response = experimentService.createExperiment(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    /**
     * GET /api/v1/experiments/{id}
     * Retrieve a single experiment with all details.
     */
    @GetMapping("/{id}")
    public ResponseEntity<ExperimentResponse> getExperiment(@PathVariable UUID id) {
        log.debug("GET /api/v1/experiments/{}", id);
        return ResponseEntity.ok(experimentService.getExperiment(id));
    }

    /**
     * GET /api/v1/experiments
     * List all experiments. Supports optional filtering by modelName and status.
     *
     * Example: GET /api/v1/experiments?modelName=BERT&status=COMPLETED
     */
    @GetMapping
    public ResponseEntity<List<ExperimentResponse>> getAllExperiments(
            @RequestParam(required = false) String modelName,
            @RequestParam(required = false) ExperimentStatus status) {

        if (modelName != null || status != null) {
            log.debug("GET /api/v1/experiments?modelName={}&status={}", modelName, status);
            return ResponseEntity.ok(experimentService.filterExperiments(modelName, status));
        }

        log.debug("GET /api/v1/experiments - fetching all");
        return ResponseEntity.ok(experimentService.getAllExperiments());
    }

    /**
     * PUT /api/v1/experiments/{id}
     * Partially update an experiment. Only provided fields are applied.
     */
    @PutMapping("/{id}")
    public ResponseEntity<ExperimentResponse> updateExperiment(
            @PathVariable UUID id,
            @Valid @RequestBody UpdateExperimentRequest request) {
        log.info("PUT /api/v1/experiments/{}", id);
        return ResponseEntity.ok(experimentService.updateExperiment(id, request));
    }

    /**
     * DELETE /api/v1/experiments/{id}
     * Permanently deletes an experiment and all its children.
     * Audit log entry is preserved.
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteExperiment(@PathVariable UUID id) {
        log.info("DELETE /api/v1/experiments/{}", id);
        experimentService.deleteExperiment(id);
        return ResponseEntity.noContent().build(); // 204 No Content
    }

    /**
     * GET /api/v1/experiments/{id}/audit
     * Retrieve full audit history for an experiment, most recent first.
     */
    @GetMapping("/{id}/audit")
    public ResponseEntity<List<AuditLog>> getAuditHistory(@PathVariable UUID id) {
        log.debug("GET /api/v1/experiments/{}/audit", id);
        return ResponseEntity.ok(experimentService.getAuditHistory(id));
    }
}
