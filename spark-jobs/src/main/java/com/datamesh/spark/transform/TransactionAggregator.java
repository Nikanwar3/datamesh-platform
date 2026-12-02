package com.datamesh.spark.transform;

import org.apache.spark.sql.Dataset;
import org.apache.spark.sql.Row;

import static org.apache.spark.sql.functions.avg;
import static org.apache.spark.sql.functions.col;
import static org.apache.spark.sql.functions.count;
import static org.apache.spark.sql.functions.round;
import static org.apache.spark.sql.functions.sum;

/**
 * Aggregates transformed transactions into daily per-customer, per-currency spend — counting only
 * COMPLETED transactions, since PENDING/FAILED/REFUNDED did not result in realized spend.
 */
public final class TransactionAggregator {

    private TransactionAggregator() {
    }

    public static Dataset<Row> aggregate(Dataset<Row> transformed) {
        return transformed
                .filter(col("status").equalTo("COMPLETED"))
                .groupBy(col("customer_id"), col("transaction_date"), col("currency"))
                .agg(
                        round(sum("amount"), 2).alias("total_amount"),
                        count("transaction_id").alias("transaction_count"),
                        round(avg("amount"), 2).alias("avg_amount")
                )
                .orderBy(col("transaction_date"), col("customer_id"));
    }
}
