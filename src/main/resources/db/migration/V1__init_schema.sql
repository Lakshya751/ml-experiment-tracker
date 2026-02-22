-- ============================================================
-- V1__init_schema.sql
-- Initial database schema for ML Experiment Tracker
--
-- Flyway versioned migration: runs once and is tracked in the
-- flyway_schema_history table. Never modify after deployment —
-- create a new migration (V2__...) for any changes.
-- ============================================================

-- Enable UUID generation function (PostgreSQL 13+)
CREATE EXTENSION IF NOT EXISTS pgcrypto;

-- ─── Experiments ──────────────────────────────────────────────────────────────
CREATE TABLE experiments (
    id              UUID        PRIMARY KEY DEFAULT gen_random_uuid(),
    name            VARCHAR(255) NOT NULL,
    description     TEXT,
    model_name      VARCHAR(255) NOT NULL,
    model_version   VARCHAR(50)  NOT NULL,
    dataset_name    VARCHAR(255) NOT NULL,
    dataset_version VARCHAR(50),
    status          VARCHAR(50)  NOT NULL DEFAULT 'CREATED',
    created_at      TIMESTAMP    NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMP    NOT NULL DEFAULT NOW(),
    created_by      VARCHAR(100),
    updated_by      VARCHAR(100),

    CONSTRAINT uk_experiment_name UNIQUE (name),
    CONSTRAINT ck_experiment_status CHECK (
        status IN ('CREATED', 'RUNNING', 'COMPLETED', 'FAILED', 'ARCHIVED')
    )
);

COMMENT ON TABLE experiments IS 'Core registry of ML experiments';
COMMENT ON COLUMN experiments.status IS 'Lifecycle state: CREATED → RUNNING → COMPLETED/FAILED → ARCHIVED';

-- ─── Hyperparameters ──────────────────────────────────────────────────────────
CREATE TABLE hyperparameters (
    id              UUID        PRIMARY KEY DEFAULT gen_random_uuid(),
    experiment_id   UUID        NOT NULL,
    param_key       VARCHAR(255) NOT NULL,
    param_value     VARCHAR(255) NOT NULL,

    CONSTRAINT fk_hyperparameter_experiment
        FOREIGN KEY (experiment_id)
        REFERENCES experiments(id)
        ON DELETE CASCADE,          -- Delete params when experiment is deleted

    CONSTRAINT uk_hyperparameter_experiment_key
        UNIQUE (experiment_id, param_key)  -- No duplicate keys per experiment
);

COMMENT ON TABLE hyperparameters IS 'Key-value training hyperparameters per experiment';

-- ─── Evaluation Metrics ───────────────────────────────────────────────────────
CREATE TABLE evaluation_metrics (
    id              UUID            PRIMARY KEY DEFAULT gen_random_uuid(),
    experiment_id   UUID            NOT NULL,
    metric_name     VARCHAR(255)    NOT NULL,
    metric_value    DOUBLE PRECISION NOT NULL,

    CONSTRAINT fk_metric_experiment
        FOREIGN KEY (experiment_id)
        REFERENCES experiments(id)
        ON DELETE CASCADE,

    CONSTRAINT uk_metric_experiment_name
        UNIQUE (experiment_id, metric_name)
);

COMMENT ON TABLE evaluation_metrics IS 'Numeric evaluation metrics (accuracy, loss, etc.) per experiment';

-- ─── Audit Logs ───────────────────────────────────────────────────────────────
-- Note: No FK to experiments — logs must survive experiment deletion
CREATE TABLE audit_logs (
    id              UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
    experiment_id   UUID         NOT NULL,    -- Intentionally plain column, not FK
    action          VARCHAR(100) NOT NULL,
    changed_by      VARCHAR(100),
    change_summary  TEXT,
    created_at      TIMESTAMP    NOT NULL DEFAULT NOW()
);

COMMENT ON TABLE audit_logs IS 'Immutable audit trail for all experiment state changes';
COMMENT ON COLUMN audit_logs.experiment_id IS 'Reference to experiment (no FK — persists after deletion)';

-- ─── Indexes ──────────────────────────────────────────────────────────────────
-- Covering indexes for the most common query patterns

CREATE INDEX idx_experiments_status
    ON experiments(status);

CREATE INDEX idx_experiments_model_name
    ON experiments(model_name);

CREATE INDEX idx_experiments_created_at
    ON experiments(created_at DESC);

CREATE INDEX idx_hyperparameters_experiment_id
    ON hyperparameters(experiment_id);

CREATE INDEX idx_metrics_experiment_id
    ON evaluation_metrics(experiment_id);

CREATE INDEX idx_audit_logs_experiment_id
    ON audit_logs(experiment_id);

CREATE INDEX idx_audit_logs_created_at
    ON audit_logs(created_at DESC);
