package com.datamesh.spark.transform;

import org.apache.spark.sql.Dataset;
import org.apache.spark.sql.Row;

import java.util.Set;

import static org.apache.spark.sql.functions.col;
import static org.apache.spark.sql.functions.upper;

/**
 * Data-quality pass over raw transaction records: drops structurally invalid rows and duplicate
 * submissions. Business-level filtering (e.g. "only COMPLETED transactions count towards spend")
 * belongs to {@link TransactionAggregator}, not here.
 */
public final class TransactionCleaner {

    private static final Set<String> VALID_STATUSES = Set.of("COMPLETED", "PENDING", "FAILED", "REFUNDED");

    private TransactionCleaner() {
    }

    public static Dataset<Row> clean(Dataset<Row> raw) {
        return raw
                .filter(col("transaction_id").isNotNull())
                .filter(col("customer_id").isNotNull())
                .filter(col("product_id").isNotNull())
                .filter(col("amount").isNotNull().and(col("amount").gt(0)))
                .filter(upper(col("status")).isin(VALID_STATUSES.toArray()))
                .dropDuplicates("transaction_id");
    }
}
