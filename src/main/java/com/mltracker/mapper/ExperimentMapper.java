package com.mltracker.mapper;

import com.mltracker.dto.request.CreateExperimentRequest;
import com.mltracker.dto.response.ExperimentResponse;
import com.mltracker.entity.EvaluationMetric;
import com.mltracker.entity.Experiment;
import com.mltracker.entity.Hyperparameter;
import org.springframework.stereotype.Component;

import java.util.Collections;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Handles conversion between entities and DTOs.
 *
 * Keeping mapping logic in a dedicated class:
 * - Keeps entities and controllers clean from mapping concerns
 * - Makes the transformation logic easy to test in isolation
 * - Centralizes the place to change if entity or DTO structure changes
 *
 * In larger projects, consider MapStruct for compile-time generated mappers.
 * For this project, manual mapping keeps things transparent and dependency-light.
 */
@Component
public class ExperimentMapper {

    /**
     * Converts a CreateExperimentRequest DTO into an Experiment entity.
     * Child entities (Hyperparameter, EvaluationMetric) are constructed
     * and linked back to the parent experiment within this method.
     */
    public Experiment toEntity(CreateExperimentRequest request) {
        Experiment experiment = Experiment.builder()
                .name(request.getName())
                .description(request.getDescription())
                .modelName(request.getModelName())
                .modelVersion(request.getModelVersion())
                .datasetName(request.getDatasetName())
                .datasetVersion(request.getDatasetVersion())
                .createdBy(request.getCreatedBy() != null ? request.getCreatedBy() : "system")
                .build();

        if (request.getHyperparameters() != null) {
            request.getHyperparameters().forEach((key, value) -> {
                Hyperparameter hp = Hyperparameter.builder()
                        .paramKey(key)
                        .paramValue(value)
                        .experiment(experiment)
                        .build();
                experiment.getHyperparameters().add(hp);
            });
        }

        if (request.getEvaluationMetrics() != null) {
            request.getEvaluationMetrics().forEach((key, value) -> {
                EvaluationMetric metric = EvaluationMetric.builder()
                        .metricName(key)
                        .metricValue(value)
                        .experiment(experiment)
                        .build();
                experiment.getEvaluationMetrics().add(metric);
            });
        }

        return experiment;
    }

    /**
     * Converts an Experiment entity into an ExperimentResponse DTO.
     * Child collections are flattened into Maps for a clean, client-friendly structure.
     */
    public ExperimentResponse toResponse(Experiment experiment) {
        Map<String, String> hyperparameters = experiment.getHyperparameters() == null
                ? Collections.emptyMap()
                : experiment.getHyperparameters().stream()
                        .collect(Collectors.toMap(
                                Hyperparameter::getParamKey,
                                Hyperparameter::getParamValue
                        ));

        Map<String, Double> metrics = experiment.getEvaluationMetrics() == null
                ? Collections.emptyMap()
                : experiment.getEvaluationMetrics().stream()
                        .collect(Collectors.toMap(
                                EvaluationMetric::getMetricName,
                                EvaluationMetric::getMetricValue
                        ));

        return ExperimentResponse.builder()
                .id(experiment.getId())
                .name(experiment.getName())
                .description(experiment.getDescription())
                .modelName(experiment.getModelName())
                .modelVersion(experiment.getModelVersion())
                .datasetName(experiment.getDatasetName())
                .datasetVersion(experiment.getDatasetVersion())
                .status(experiment.getStatus())
                .hyperparameters(hyperparameters)
                .evaluationMetrics(metrics)
                .createdAt(experiment.getCreatedAt())
                .updatedAt(experiment.getUpdatedAt())
                .createdBy(experiment.getCreatedBy())
                .updatedBy(experiment.getUpdatedBy())
                .build();
    }
}
