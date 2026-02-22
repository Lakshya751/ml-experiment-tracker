package com.mltracker.repository;

import com.mltracker.entity.AuditLog;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

/**
 * Data access layer for AuditLog entities.
 *
 * Results are returned in descending order (most recent first)
 * which is the natural order for audit history viewing.
 */
@Repository
public interface AuditLogRepository extends JpaRepository<AuditLog, UUID> {

    List<AuditLog> findByExperimentIdOrderByCreatedAtDesc(UUID experimentId);
}
