package com.datamesh.spark;

import org.apache.spark.sql.SparkSession;

/** Lightweight local SparkSession for unit tests, with no Iceberg/S3A wiring. */
public final class SparkTestSession {

    private static final SparkSession INSTANCE = SparkSession.builder()
            .appName("datamesh-spark-jobs-test")
            .master("local[2]")
            .config("spark.ui.enabled", "false")
            .config("spark.sql.shuffle.partitions", "2")
            .getOrCreate();

    private SparkTestSession() {
    }

    public static SparkSession get() {
        return INSTANCE;
    }
}
