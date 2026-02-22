package com.mltracker.dto.response;

import com.mltracker.enums.ExperimentStatus;
import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.UUID;

/**
 * DTO returned to the client after any experiment operation.
 *
 * Contains only the fields that are safe and meaningful to expose externally.
 * Internal JPA/Hibernate state is never included.
 *
 * Using @Builder allows clean construction in the mapper without needing
 * verbose setters or an all-args constructor call.
 */
@Data
@Builder
public class ExperimentResponse {

    private UUID id;
    private String name;
    private String description;
    private String modelName;
    private String modelVersion;
    private String datasetName;
    private String datasetVersion;
    private ExperimentStatus status;

    /** Flattened from the Hyperparameter entity list for easy consumption. */
    private Map<String, String> hyperparameters;

    /** Flattened from the EvaluationMetric entity list for easy consumption. */
    private Map<String, Double> evaluationMetrics;

    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private String createdBy;
    private String updatedBy;
}
