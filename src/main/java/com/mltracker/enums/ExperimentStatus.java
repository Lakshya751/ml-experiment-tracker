package com.mltracker.enums;

/**
 * Represents the lifecycle states of a machine learning experiment.
 * Always stored as STRING in the database — never ORDINAL — to prevent
 * data corruption if enum values are ever reordered.
 */
public enum ExperimentStatus {
    CREATED,    // Initial state — experiment registered but not yet started
    RUNNING,    // Training/evaluation is currently in progress
    COMPLETED,  // Successfully finished
    FAILED,     // Ended with an error or unacceptable result
    ARCHIVED    // Retained for reference but no longer active
}
