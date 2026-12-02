package com.datamesh.spark.config;

import org.apache.spark.sql.SparkSession;

/**
 * Builds a {@link SparkSession} wired for Iceberg table storage on MinIO (S3-compatible object
 * storage). All connection details come from environment variables so nothing is hardcoded;
 * sensible localhost defaults are provided for the docker-compose demo environment.
 */
public final class SparkSessionFactory {

    private SparkSessionFactory() {
    }

    public static SparkSession create(String appName) {
        String minioEndpoint = env("MINIO_ENDPOINT", "http://localhost:9000");
        String minioAccessKey = env("MINIO_ACCESS_KEY", "minioadmin");
        String minioSecretKey = env("MINIO_SECRET_KEY", "minioadmin");
        String warehousePath = env("ICEBERG_WAREHOUSE", "s3a://datamesh/warehouse");

        return SparkSession.builder()
                .appName(appName)
                .master(env("SPARK_MASTER", "local[*]"))
                // S3A filesystem talking to MinIO instead of real AWS S3
                .config("spark.hadoop.fs.s3a.endpoint", minioEndpoint)
                .config("spark.hadoop.fs.s3a.access.key", minioAccessKey)
                .config("spark.hadoop.fs.s3a.secret.key", minioSecretKey)
                .config("spark.hadoop.fs.s3a.path.style.access", "true")
                .config("spark.hadoop.fs.s3a.impl", "org.apache.hadoop.fs.s3a.S3AFileSystem")
                .config("spark.hadoop.fs.s3a.connection.ssl.enabled", "false")
                // Iceberg catalog "local", backed by a Hadoop-style catalog rooted at the MinIO warehouse
                .config("spark.sql.catalog.local", "org.apache.iceberg.spark.SparkCatalog")
                .config("spark.sql.catalog.local.type", "hadoop")
                .config("spark.sql.catalog.local.warehouse", warehousePath)
                .config("spark.sql.extensions", "org.apache.iceberg.spark.extensions.IcebergSparkSessionExtensions")
                .getOrCreate();
    }

    private static String env(String key, String defaultValue) {
        String value = System.getenv(key);
        return (value == null || value.isBlank()) ? defaultValue : value;
    }
}
