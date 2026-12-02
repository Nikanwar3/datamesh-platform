package com.datamesh.spark.transform;

import org.apache.spark.sql.Dataset;
import org.apache.spark.sql.Row;
import org.apache.spark.sql.types.DataTypes;

import static org.apache.spark.sql.functions.col;
import static org.apache.spark.sql.functions.to_date;
import static org.apache.spark.sql.functions.to_timestamp;
import static org.apache.spark.sql.functions.upper;

/**
 * Normalizes cleaned transaction records: consistent currency casing, parsed timestamps, and a
 * derived transaction_date used as the aggregation grain.
 */
public final class TransactionTransformer {

    private TransactionTransformer() {
    }

    public static Dataset<Row> transform(Dataset<Row> cleaned) {
        Dataset<Row> withTimestamp = cleaned
                .withColumn("transaction_ts", to_timestamp(col("transaction_ts")))
                .withColumn("currency", upper(col("currency")))
                .withColumn("amount", col("amount").cast(DataTypes.createDecimalType(18, 2)))
                .withColumn("status", upper(col("status")));

        return withTimestamp.withColumn("transaction_date", to_date(col("transaction_ts")));
    }
}
