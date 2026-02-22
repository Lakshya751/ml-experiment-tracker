package com.mltracker.dto.request;

import jakarta.validation.constraints.*;
import lombok.Data;

import java.util.Map;

/**
 * DTO for creating a new experiment.
 *
 * Why a separate DTO (not the entity)?
 * - Prevents clients from setting internal fields like id, createdAt, status
 * - Decouples the API contract from the database schema
 * - Allows independent validation rules on input vs. entity constraints
 */
@Data
public class CreateExperimentRequest {

    @NotBlank(message = "Experiment name is required")
    @Size(min = 3, max = 255, message = "Name must be between 3 and 255 characters")
    private String name;

    @Size(max = 2000, message = "Description cannot exceed 2000 characters")
    private String description;

    @NotBlank(message = "Model name is required")
    @Size(max = 255, message = "Model name cannot exceed 255 characters")
    private String modelName;

    @NotBlank(message = "Model version is required")
    @Pattern(
            regexp = "^\\d+\\.\\d+(\\.\\d+)?$",
            message = "Version must follow semantic versioning format (e.g., 1.0 or 1.0.0)"
    )
    private String modelVersion;

    @NotBlank(message = "Dataset name is required")
    @Size(max = 255, message = "Dataset name cannot exceed 255 characters")
    private String datasetName;

    @Size(max = 50, message = "Dataset version cannot exceed 50 characters")
    private String datasetVersion;

    /**
     * Key-value pairs for hyperparameters.
     * Example: {"learning_rate": "0.001", "batch_size": "32", "epochs": "10"}
     */
    private Map<String, String> hyperparameters;

    /**
     * Key-value pairs for evaluation metrics.
     * Example: {"accuracy": 0.95, "loss": 0.12, "f1_score": 0.93}
     */
    private Map<String, Double> evaluationMetrics;

    /** Optional: the researcher or system creating this experiment. */
    @Size(max = 100, message = "Created by cannot exceed 100 characters")
    private String createdBy;
}
