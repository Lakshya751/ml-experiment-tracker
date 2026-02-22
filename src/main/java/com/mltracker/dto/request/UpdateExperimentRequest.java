package com.mltracker.dto.request;

import com.mltracker.enums.ExperimentStatus;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.util.Map;

/**
 * DTO for partial updates to an existing experiment.
 *
 * All fields are optional — only non-null fields will be applied.
 * This is a PATCH-style update even though the endpoint uses PUT,
 * giving researchers flexibility to update only what changed.
 *
 * Fields intentionally excluded from updates:
 * - name: changing the name of an experiment is confusing for tracking purposes
 * - modelName / modelVersion: these define the experiment identity; create a new experiment instead
 * - datasetName: same reason
 * - createdAt / createdBy: immutable audit fields
 */
@Data
public class UpdateExperimentRequest {

    @Size(max = 2000, message = "Description cannot exceed 2000 characters")
    private String description;

    /** Status transitions are validated in the service layer for business rule enforcement. */
    private ExperimentStatus status;

    /**
     * Replaces all existing hyperparameters when provided.
     * Pass null to leave hyperparameters unchanged.
     * Pass an empty map to clear all hyperparameters.
     */
    private Map<String, String> hyperparameters;

    /**
     * Replaces all existing evaluation metrics when provided.
     * Pass null to leave metrics unchanged.
     * Pass an empty map to clear all metrics.
     */
    private Map<String, Double> evaluationMetrics;

    @Size(max = 100, message = "Updated by cannot exceed 100 characters")
    private String updatedBy;
}
