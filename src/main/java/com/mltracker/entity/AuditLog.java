package com.mltracker.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.UuidGenerator;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Immutable audit trail record for every state change on an experiment.
 *
 * Design note: AuditLog intentionally does NOT have a @ManyToOne relationship
 * to Experiment. This ensures audit logs survive even if the experiment is deleted,
 * preserving compliance and historical traceability. The experimentId is stored
 * as a plain UUID column (not a FK).
 *
 * All fields are effectively immutable — there is no @PreUpdate hook and the
 * entity should never be updated after creation.
 */
@Entity
@Table(name = "audit_logs")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AuditLog {

    @Id
    @UuidGenerator
    @Column(name = "id", updatable = false, nullable = false)
    private UUID id;

    /** Stored as plain column (not FK) so logs persist after experiment deletion. */
    @Column(name = "experiment_id", nullable = false)
    private UUID experimentId;

    /** The action performed: CREATED, UPDATED, STATUS_CHANGED, DELETED, etc. */
    @Column(name = "action", nullable = false, length = 100)
    private String action;

    /** The user or system component that triggered the change. */
    @Column(name = "changed_by", length = 100)
    private String changedBy;

    /** Human-readable summary of what changed. */
    @Column(name = "change_summary", columnDefinition = "TEXT")
    private String changeSummary;

    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
    }
}
