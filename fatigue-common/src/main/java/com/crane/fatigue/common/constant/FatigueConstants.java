package com.crane.fatigue.common.constant;

public final class FatigueConstants {

    private FatigueConstants() {
    }

    public static final double DEFAULT_THRESHOLD_STRESS = 0.0;

    public static final double DEFAULT_MIN_STRESS_RANGE = 1.0;

    public static final double DEFAULT_M = 3.0;

    public static final double DEFAULT_C = 1.0e12;

    public static final double DEFAULT_CRITICAL_DAMAGE = 1.0;

    public static final int DEFAULT_HOURS_PER_YEAR = 2000;

    public static final int DEFAULT_CHUNK_SIZE = 100000;

    public static final int DEFAULT_PARALLEL_THREADS = Runtime.getRuntime().availableProcessors();

    public static final String TASK_STATUS_PENDING = "PENDING";
    public static final String TASK_STATUS_RUNNING = "RUNNING";
    public static final String TASK_STATUS_COMPLETED = "COMPLETED";
    public static final String TASK_STATUS_FAILED = "FAILED";

    public static final String CSV_HEADER_TIMESTAMP = "timestamp";
    public static final String CSV_HEADER_STRESS = "stress";

    public static final long MAX_FILE_SIZE = 500 * 1024 * 1024;

}
