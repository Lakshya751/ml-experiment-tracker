package com.mltracker.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.UuidGenerator;

import java.util.UUID;

/**
 * Stores a single key-value hyperparameter belonging to an experiment.
 *
 * Examples: learning_rate=0.001, batch_size=32, optimizer=adam
 *
 * The composite unique constraint ensures the same param key
 * cannot appear twice within one experiment.
 */
@Entity
@Table(
        name = "hyperparameters",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_hyperparameter_experiment_key",
                        columnNames = {"experiment_id", "param_key"}
                )
        }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Hyperparameter {

    @Id
    @UuidGenerator
    @Column(name = "id", updatable = false, nullable = false)
    private UUID id;

    /**
     * Many hyperparameters belong to one experiment.
     * FetchType.LAZY: don't auto-load the full experiment when loading a param.
     * @JoinColumn explicitly names the FK column.
     */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "experiment_id", nullable = false)
    private Experiment experiment;

    @Column(name = "param_key", nullable = false, length = 255)
    private String paramKey;

    @Column(name = "param_value", nullable = false, length = 255)
    private String paramValue;
}
