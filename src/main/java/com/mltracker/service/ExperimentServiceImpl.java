package com.mltracker.service;

import com.mltracker.dto.request.CreateExperimentRequest;
import com.mltracker.dto.request.UpdateExperimentRequest;
import com.mltracker.dto.response.ExperimentResponse;
import com.mltracker.entity.AuditLog;
import com.mltracker.entity.EvaluationMetric;
import com.mltracker.entity.Experiment;
import com.mltracker.entity.Hyperparameter;
import com.mltracker.enums.ExperimentStatus;
import com.mltracker.exception.DuplicateExperimentException;
import com.mltracker.exception.ExperimentNotFoundException;
import com.mltracker.mapper.ExperimentMapper;
import com.mltracker.repository.AuditLogRepository;
import com.mltracker.repository.ExperimentRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Core business logic for ML experiment tracking.
 *
 * Key design decisions:
 *
 * 1. @Transactional on mutating methods: ensures all DB operations in one method
 *    are atomic. If any step fails, the entire operation rolls back.
 *
 * 2. @Transactional(readOnly = true) on queries: Hibernate skips dirty checking
 *    on entities loaded in read-only transactions, improving query performance.
 *
 * 3. Service layer owns business rules (duplicate check, status transitions).
 *    The controller is kept thin — it only handles HTTP concerns.
 *
 * 4. Audit logs are saved within the same transaction as the change.
 *    If the audit log save fails, the entire operation rolls back, ensuring
 *    the audit trail is always consistent with actual data changes.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class ExperimentServiceImpl implements ExperimentService {

    private final ExperimentRepository experimentRepository;
    private final AuditLogRepository auditLogRepository;
    private final ExperimentMapper mapper;

    @Override
    @Transactional
    public ExperimentResponse createExperiment(CreateExperimentRequest request) {
        log.info("Attempting to create experiment with name: '{}'", request.getName());

        // Business rule: experiment names must be globally unique
        if (experimentRepository.existsByName(request.getName())) {
            throw new DuplicateExperimentException(
                    "Experiment with name '" + request.getName() + "' already exists. " +
                    "Use a unique name or update the existing experiment.");
        }

        Experiment experiment = mapper.toEntity(request);
        Experiment saved = experimentRepository.save(experiment);

        saveAuditLog(
                saved.getId(),
                "CREATED",
                saved.getCreatedBy(),
                String.format("Experiment '%s' created with model %s v%s, dataset '%s'",
                        saved.getName(), saved.getModelName(), saved.getModelVersion(), saved.getDatasetName())
        );

        log.info("Experiment created successfully. ID: {}, Name: '{}'", saved.getId(), saved.getName());
        return mapper.toResponse(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public ExperimentResponse getExperiment(UUID id) {
        log.debug("Fetching experiment with ID: {}", id);

        // Uses JOIN FETCH query to load children in a single SQL call (avoids N+1)
        Experiment experiment = experimentRepository.findByIdWithDetails(id)
                .orElseThrow(() -> new ExperimentNotFoundException(
                        "Experiment not found with id: " + id));

        return mapper.toResponse(experiment);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ExperimentResponse> getAllExperiments() {
        log.debug("Fetching all experiments");
        return experimentRepository.findAll()
                .stream()
                .map(mapper::toResponse)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional
    public ExperimentResponse updateExperiment(UUID id, UpdateExperimentRequest request) {
        log.info("Updating experiment with ID: {}", id);

        Experiment experiment = experimentRepository.findByIdWithDetails(id)
                .orElseThrow(() -> new ExperimentNotFoundException(
                        "Experiment not found with id: " + id));

        StringBuilder changes = new StringBuilder();

        if (request.getDescription() != null) {
            changes.append("Description updated. ");
            experiment.setDescription(request.getDescription());
        }

        if (request.getStatus() != null) {
            validateStatusTransition(experiment.getStatus(), request.getStatus());
            changes.append(String.format("Status: %s → %s. ",
                    experiment.getStatus(), request.getStatus()));
            experiment.setStatus(request.getStatus());
        }

        if (request.getHyperparameters() != null) {
            // Clear old entries then add new ones.
            // orphanRemoval = true on the entity ensures old rows are deleted from DB.
            experiment.getHyperparameters().clear();
            request.getHyperparameters().forEach((key, value) ->
                    experiment.getHyperparameters().add(
                            Hyperparameter.builder()
                                    .paramKey(key)
                                    .paramValue(value)
                                    .experiment(experiment)
                                    .build()
                    )
            );
            changes.append("Hyperparameters replaced. ");
        }

        if (request.getEvaluationMetrics() != null) {
            experiment.getEvaluationMetrics().clear();
            request.getEvaluationMetrics().forEach((key, value) ->
                    experiment.getEvaluationMetrics().add(
                            EvaluationMetric.builder()
                                    .metricName(key)
                                    .metricValue(value)
                                    .experiment(experiment)
                                    .build()
                    )
            );
            changes.append("Evaluation metrics replaced. ");
        }

        if (request.getUpdatedBy() != null) {
            experiment.setUpdatedBy(request.getUpdatedBy());
        }

        Experiment updated = experimentRepository.save(experiment);

        saveAuditLog(
                updated.getId(),
                "UPDATED",
                request.getUpdatedBy(),
                changes.length() > 0 ? changes.toString().trim() : "No changes detected"
        );

        log.info("Experiment updated. ID: {}, Changes: {}", id, changes);
        return mapper.toResponse(updated);
    }

    @Override
    @Transactional
    public void deleteExperiment(UUID id) {
        log.info("Deleting experiment with ID: {}", id);

        Experiment experiment = experimentRepository.findById(id)
                .orElseThrow(() -> new ExperimentNotFoundException(
                        "Experiment not found with id: " + id));

        String name = experiment.getName();
        experimentRepository.delete(experiment);

        // Audit log is saved AFTER deletion but within the same transaction.
        // Because AuditLog.experimentId is a plain column (not FK), it survives deletion.
        saveAuditLog(id, "DELETED", "system",
                String.format("Experiment '%s' permanently deleted.", name));

        log.info("Experiment '{}' deleted. ID: {}", name, id);
    }

    @Override
    @Transactional(readOnly = true)
    public List<AuditLog> getAuditHistory(UUID id) {
        if (!experimentRepository.existsById(id)) {
            throw new ExperimentNotFoundException("Experiment not found with id: " + id);
        }
        return auditLogRepository.findByExperimentIdOrderByCreatedAtDesc(id);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ExperimentResponse> filterExperiments(String modelName, ExperimentStatus status) {
        return experimentRepository.findByFilters(modelName, status)
                .stream()
                .map(mapper::toResponse)
                .collect(Collectors.toList());
    }

    // ─── Private Helpers ────────────────────────────────────────────────────────

    /**
     * Persists an audit log entry. Called within the parent transaction so
     * if the log save fails, the entire operation rolls back.
     */
    private void saveAuditLog(UUID experimentId, String action, String changedBy, String summary) {
        AuditLog auditLog = AuditLog.builder()
                .experimentId(experimentId)
                .action(action)
                .changedBy(changedBy != null ? changedBy : "system")
                .changeSummary(summary)
                .build();
        auditLogRepository.save(auditLog);
    }

    /**
     * Enforces valid status state machine transitions.
     *
     * Allowed transitions:
     * CREATED  → RUNNING, ARCHIVED
     * RUNNING  → COMPLETED, FAILED, ARCHIVED
     * FAILED   → RUNNING (retry), ARCHIVED
     * COMPLETED → ARCHIVED
     * ARCHIVED  → (terminal, no transitions)
     */
    private void validateStatusTransition(ExperimentStatus current, ExperimentStatus next) {
        boolean valid = switch (current) {
            case CREATED   -> next == ExperimentStatus.RUNNING   || next == ExperimentStatus.ARCHIVED;
            case RUNNING   -> next == ExperimentStatus.COMPLETED || next == ExperimentStatus.FAILED
                                                                 || next == ExperimentStatus.ARCHIVED;
            case FAILED    -> next == ExperimentStatus.RUNNING   || next == ExperimentStatus.ARCHIVED;
            case COMPLETED -> next == ExperimentStatus.ARCHIVED;
            case ARCHIVED  -> false; // Terminal state
        };

        if (!valid) {
            throw new IllegalArgumentException(
                    String.format("Invalid status transition from %s to %s. " +
                                  "Check allowed transitions in the API documentation.", current, next));
        }
    }
}
