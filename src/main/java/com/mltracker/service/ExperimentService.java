package com.mltracker.service;

import com.mltracker.dto.request.CreateExperimentRequest;
import com.mltracker.dto.request.UpdateExperimentRequest;
import com.mltracker.dto.response.ExperimentResponse;
import com.mltracker.entity.AuditLog;
import com.mltracker.enums.ExperimentStatus;

import java.util.List;
import java.util.UUID;

/**
 * Service interface defining the business contract for experiment operations.
 *
 * Why an interface?
 * - Enforces a clean contract independent of implementation details
 * - Enables easy mocking in unit tests without loading Spring context
 * - Allows swapping implementations (e.g., a cached version) without touching controllers
 * - Follows the Dependency Inversion Principle (depend on abstractions, not concretions)
 */
public interface ExperimentService {

    /**
     * Registers a new ML experiment.
     * @throws com.mltracker.exception.DuplicateExperimentException if name already exists
     */
    ExperimentResponse createExperiment(CreateExperimentRequest request);

    /**
     * Retrieves an experiment by its ID including hyperparameters and metrics.
     * @throws com.mltracker.exception.ExperimentNotFoundException if not found
     */
    ExperimentResponse getExperiment(UUID id);

    /**
     * Returns all experiments. In production, use the paginated version.
     */
    List<ExperimentResponse> getAllExperiments();

    /**
     * Applies partial updates to an existing experiment.
     * Only non-null fields in the request are updated.
     * @throws com.mltracker.exception.ExperimentNotFoundException if not found
     */
    ExperimentResponse updateExperiment(UUID id, UpdateExperimentRequest request);

    /**
     * Permanently deletes an experiment and its children (via cascade).
     * An audit log entry is preserved even after deletion.
     * @throws com.mltracker.exception.ExperimentNotFoundException if not found
     */
    void deleteExperiment(UUID id);

    /**
     * Returns the full audit trail for an experiment, most recent first.
     * @throws com.mltracker.exception.ExperimentNotFoundException if experiment not found
     */
    List<AuditLog> getAuditHistory(UUID id);

    /**
     * Filters experiments by optional model name and/or status.
     * Either parameter may be null to skip that filter.
     */
    List<ExperimentResponse> filterExperiments(String modelName, ExperimentStatus status);
}
