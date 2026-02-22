package com.mltracker.entity;

import com.mltracker.enums.ExperimentStatus;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.UuidGenerator;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Core entity representing a machine learning experiment.
 *
 * Design decisions:
 * - UUID primary key: safe for distributed systems, avoids sequential ID leaking
 * - EnumType.STRING: immune to enum reordering, self-documenting in DB
 * - FetchType.LAZY on collections: avoid loading all children on every query
 * - CascadeType.ALL + orphanRemoval: child lifecycle fully managed by parent
 * - @PrePersist / @PreUpdate: JPA lifecycle hooks for timestamp automation
 */
@Entity
@Table(name = "experiments")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Experiment {

    @Id
    @UuidGenerator
    @Column(name = "id", updatable = false, nullable = false)
    private UUID id;

    @Column(name = "name", nullable = false, unique = true, length = 255)
    private String name;

    @Column(name = "description", columnDefinition = "TEXT")
    private String description;

    @Column(name = "model_name", nullable = false, length = 255)
    private String modelName;

    @Column(name = "model_version", nullable = false, length = 50)
    private String modelVersion;

    @Column(name = "dataset_name", nullable = false, length = 255)
    private String datasetName;

    @Column(name = "dataset_version", length = 50)
    private String datasetVersion;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 50)
    private ExperimentStatus status;

    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    @Column(name = "created_by", updatable = false, length = 100)
    private String createdBy;

    @Column(name = "updated_by", length = 100)
    private String updatedBy;

    /**
     * One experiment owns many hyperparameters.
     * orphanRemoval = true: removing a Hyperparameter from this list deletes it from DB.
     * CascadeType.ALL: save/delete operations cascade automatically.
     */
    @OneToMany(
            mappedBy = "experiment",
            cascade = CascadeType.ALL,
            orphanRemoval = true,
            fetch = FetchType.LAZY
    )
    @Builder.Default
    private List<Hyperparameter> hyperparameters = new ArrayList<>();

    @OneToMany(
            mappedBy = "experiment",
            cascade = CascadeType.ALL,
            orphanRemoval = true,
            fetch = FetchType.LAZY
    )
    @Builder.Default
    private List<EvaluationMetric> evaluationMetrics = new ArrayList<>();

    /** Called by JPA before the first INSERT. Sets timestamps and default status. */
    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
        updatedAt = LocalDateTime.now();
        if (status == null) {
            status = ExperimentStatus.CREATED;
        }
    }

    /** Called by JPA before every UPDATE. Keeps updatedAt current. */
    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }
}
