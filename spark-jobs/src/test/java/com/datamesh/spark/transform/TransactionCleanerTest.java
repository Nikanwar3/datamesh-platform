package com.datamesh.spark.transform;

import com.datamesh.spark.SparkTestSession;
import org.apache.spark.sql.Dataset;
import org.apache.spark.sql.Row;
import org.apache.spark.sql.SparkSession;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class TransactionCleanerTest {

    private final SparkSession spark = SparkTestSession.get();

    @Test
    void clean_removesRowsWithNullRequiredFields() {
        Dataset<Row> raw = TransactionFixtures.raw(spark,
                new Object[]{"txn-1", "cust-1", "prod-1", 10.0, "usd", "2024-01-01T10:00:00Z", "COMPLETED"},
                new Object[]{"txn-2", null, "prod-1", 10.0, "usd", "2024-01-01T10:00:00Z", "COMPLETED"},
                new Object[]{"txn-3", "cust-1", null, 10.0, "usd", "2024-01-01T10:00:00Z", "COMPLETED"},
                new Object[]{"txn-4", "cust-1", "prod-1", null, "usd", "2024-01-01T10:00:00Z", "COMPLETED"}
        );

        List<String> survivingIds = TransactionCleaner.clean(raw)
                .select("transaction_id").as(org.apache.spark.sql.Encoders.STRING()).collectAsList();

        assertThat(survivingIds).containsExactly("txn-1");
    }

    @Test
    void clean_removesNonPositiveAmounts() {
        Dataset<Row> raw = TransactionFixtures.raw(spark,
                new Object[]{"txn-1", "cust-1", "prod-1", 10.0, "usd", "2024-01-01T10:00:00Z", "COMPLETED"},
                new Object[]{"txn-2", "cust-1", "prod-1", -5.0, "usd", "2024-01-01T10:00:00Z", "COMPLETED"},
                new Object[]{"txn-3", "cust-1", "prod-1", 0.0, "usd", "2024-01-01T10:00:00Z", "COMPLETED"}
        );

        long count = TransactionCleaner.clean(raw).count();

        assertThat(count).isEqualTo(1);
    }

    @Test
    void clean_removesInvalidStatusValues() {
        Dataset<Row> raw = TransactionFixtures.raw(spark,
                new Object[]{"txn-1", "cust-1", "prod-1", 10.0, "usd", "2024-01-01T10:00:00Z", "COMPLETED"},
                new Object[]{"txn-2", "cust-1", "prod-1", 10.0, "usd", "2024-01-01T10:00:00Z", "BOGUS_STATUS"}
        );

        long count = TransactionCleaner.clean(raw).count();

        assertThat(count).isEqualTo(1);
    }

    @Test
    void clean_dropsDuplicateTransactionIds() {
        Dataset<Row> raw = TransactionFixtures.raw(spark,
                new Object[]{"txn-1", "cust-1", "prod-1", 10.0, "usd", "2024-01-01T10:00:00Z", "COMPLETED"},
                new Object[]{"txn-1", "cust-1", "prod-1", 10.0, "usd", "2024-01-01T10:00:00Z", "COMPLETED"}
        );

        long count = TransactionCleaner.clean(raw).count();

        assertThat(count).isEqualTo(1);
    }
}
