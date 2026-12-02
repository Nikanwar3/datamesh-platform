package com.datamesh.spark.transform;

import com.datamesh.spark.SparkTestSession;
import org.apache.spark.sql.Dataset;
import org.apache.spark.sql.Row;
import org.apache.spark.sql.SparkSession;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.sql.Date;

import static org.assertj.core.api.Assertions.assertThat;

class TransactionTransformerTest {

    private final SparkSession spark = SparkTestSession.get();

    @Test
    void transform_normalizesCurrencyAndStatusToUppercase() {
        Dataset<Row> cleaned = TransactionFixtures.raw(spark,
                new Object[]{"txn-1", "cust-1", "prod-1", 10.0, "usd", "2024-01-01T10:00:00Z", "completed"});

        Row row = TransactionTransformer.transform(cleaned).first();

        assertThat(row.<String>getAs("currency")).isEqualTo("USD");
        assertThat(row.<String>getAs("status")).isEqualTo("COMPLETED");
    }

    @Test
    void transform_parsesTimestampAndDerivesTransactionDate() {
        Dataset<Row> cleaned = TransactionFixtures.raw(spark,
                new Object[]{"txn-1", "cust-1", "prod-1", 10.0, "usd", "2024-01-15T10:00:00Z", "completed"});

        Row row = TransactionTransformer.transform(cleaned).first();
        Date transactionDate = row.getAs("transaction_date");

        assertThat(transactionDate.toString()).isEqualTo(Date.valueOf("2024-01-15").toString());
    }

    @Test
    void transform_castsAmountToTwoDecimalPlaces() {
        Dataset<Row> cleaned = TransactionFixtures.raw(spark,
                new Object[]{"txn-1", "cust-1", "prod-1", 10.5, "usd", "2024-01-15T10:00:00Z", "completed"});

        Row row = TransactionTransformer.transform(cleaned).first();

        BigDecimal amount = row.getAs("amount");
        assertThat(amount.doubleValue()).isEqualTo(10.5);
    }
}
