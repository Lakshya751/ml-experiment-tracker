package com.mltracker.repository;

import com.mltracker.entity.Experiment;
import com.mltracker.enums.ExperimentStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Data access layer for Experiment entities.
 *
 * Extends JpaRepository which provides:
 * save(), findById(), findAll(), delete(), count(), existsById(), and more.
 *
 * The findByIdWithDetails query uses JOIN FETCH to eagerly load
 * hyperparameters and metrics in a single SQL query, preventing the N+1 problem
 * that would occur if we relied on lazy loading within a closed transaction.
 */
@Repository
public interface ExperimentRepository extends JpaRepository<Experiment, UUID> {

    Optional<Experiment> findByName(String name);

    boolean existsByName(String name);

    List<Experiment> findByStatus(ExperimentStatus status);

    List<Experiment> findByModelName(String modelName);

    Page<Experiment> findAll(Pageable pageable);

    /**
     * Loads experiment with all child collections in a single JOIN query.
     * Critical for detail views — avoids lazy loading failures and N+1 queries.
     *
     * JPQL (not SQL) — operates on entity/field names, not table/column names.
     */
    @Query("SELECT DISTINCT e FROM Experiment e " +
           "LEFT JOIN FETCH e.hyperparameters " +
           "LEFT JOIN FETCH e.evaluationMetrics " +
           "WHERE e.id = :id")
    Optional<Experiment> findByIdWithDetails(@Param("id") UUID id);

    /**
     * Efficiently searches by model name and status without loading children.
     * Useful for listing/filtering experiments in dashboards.
     */
    @Query("SELECT e FROM Experiment e WHERE " +
           "(:modelName IS NULL OR e.modelName = :modelName) AND " +
           "(:status IS NULL OR e.status = :status)")
    List<Experiment> findByFilters(
            @Param("modelName") String modelName,
            @Param("status") ExperimentStatus status
    );
}
