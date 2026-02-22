package com.mltracker.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.UuidGenerator;

import java.util.UUID;

/**
 * Stores a single named metric from model evaluation.
 *
 * Examples: accuracy=0.95, precision=0.93, recall=0.94, f1_score=0.935, loss=0.12
 *
 * Uses Double for metric values to accommodate the full range of ML metric outputs.
 * The composite unique constraint prevents duplicate metric names per experiment.
 */
@Entity
@Table(
        name = "evaluation_metrics",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_metric_experiment_name",
                        columnNames = {"experiment_id", "metric_name"}
                )
        }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class EvaluationMetric {

    @Id
    @UuidGenerator
    @Column(name = "id", updatable = false, nullable = false)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "experiment_id", nullable = false)
    private Experiment experiment;

    @Column(name = "metric_name", nullable = false, length = 255)
    private String metricName;

    @Column(name = "metric_value", nullable = false)
    private Double metricValue;
}
