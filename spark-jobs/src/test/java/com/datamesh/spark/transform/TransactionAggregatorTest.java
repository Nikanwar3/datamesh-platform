package com.datamesh.spark.transform;

import com.datamesh.spark.SparkTestSession;
import org.apache.spark.sql.Dataset;
import org.apache.spark.sql.Row;
import org.apache.spark.sql.SparkSession;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class TransactionAggregatorTest {

    private final SparkSession spark = SparkTestSession.get();

    @Test
    void aggregate_sumsCompletedTransactionsPerCustomerDateAndCurrency() {
        Dataset<Row> raw = TransactionFixtures.raw(spark,
                new Object[]{"txn-1", "cust-1", "prod-1", 10.0, "usd", "2024-01-01T10:00:00Z", "COMPLETED"},
                new Object[]{"txn-2", "cust-1", "prod-2", 15.0, "usd", "2024-01-01T11:00:00Z", "COMPLETED"},
                new Object[]{"txn-3", "cust-1", "prod-3", 999.0, "usd", "2024-01-02T11:00:00Z", "COMPLETED"}
        );
        Dataset<Row> transformed = TransactionTransformer.transform(raw);

        List<Row> result = TransactionAggregator.aggregate(transformed).collectAsList();

        assertThat(result).hasSize(2);
        Row firstDay = result.get(0);
        assertThat(((BigDecimal) firstDay.getAs("total_amount")).doubleValue()).isEqualTo(25.0);
        assertThat(firstDay.<Long>getAs("transaction_count")).isEqualTo(2L);
    }

    @Test
    void aggregate_excludesNonCompletedTransactions() {
        Dataset<Row> raw = TransactionFixtures.raw(spark,
                new Object[]{"txn-1", "cust-1", "prod-1", 10.0, "usd", "2024-01-01T10:00:00Z", "COMPLETED"},
                new Object[]{"txn-2", "cust-1", "prod-2", 500.0, "usd", "2024-01-01T11:00:00Z", "REFUNDED"},
                new Object[]{"txn-3", "cust-1", "prod-3", 300.0, "usd", "2024-01-01T12:00:00Z", "FAILED"}
        );
        Dataset<Row> transformed = TransactionTransformer.transform(raw);

        List<Row> result = TransactionAggregator.aggregate(transformed).collectAsList();

        assertThat(result).hasSize(1);
        assertThat(((BigDecimal) result.get(0).getAs("total_amount")).doubleValue()).isEqualTo(10.0);
    }
}
