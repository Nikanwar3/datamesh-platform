package com.datamesh.spark;

import com.datamesh.spark.transform.TransactionAggregator;
import com.datamesh.spark.transform.TransactionCleaner;
import com.datamesh.spark.transform.TransactionTransformer;
import org.apache.spark.sql.Dataset;
import org.apache.spark.sql.Row;
import org.apache.spark.sql.SparkSession;
import org.apache.spark.sql.types.DataTypes;
import org.apache.spark.sql.types.Metadata;
import org.apache.spark.sql.types.StructField;
import org.apache.spark.sql.types.StructType;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * End-to-end smoke test over the real shipped sample dataset (read -&gt; clean -&gt; transform -&gt;
 * aggregate), stopping short of the Iceberg write since that requires a live MinIO endpoint.
 */
class TransactionPipelineSmokeTest {

    private static final StructType SCHEMA = new StructType(new StructField[]{
            new StructField("transaction_id", DataTypes.StringType, true, Metadata.empty()),
            new StructField("customer_id", DataTypes.StringType, true, Metadata.empty()),
            new StructField("product_id", DataTypes.StringType, true, Metadata.empty()),
            new StructField("amount", DataTypes.DoubleType, true, Metadata.empty()),
            new StructField("currency", DataTypes.StringType, true, Metadata.empty()),
            new StructField("transaction_ts", DataTypes.StringType, true, Metadata.empty()),
            new StructField("status", DataTypes.StringType, true, Metadata.empty()),
    });

    private final SparkSession spark = SparkTestSession.get();

    @Test
    void sampleDataset_survivesCleaningAndProducesAggregates() {
        Dataset<Row> raw = spark.read()
                .option("header", "true")
                .schema(SCHEMA)
                .csv("src/main/resources/sample-data/transactions.csv");

        long rawCount = raw.count();
        Dataset<Row> cleaned = TransactionCleaner.clean(raw);
        long cleanedCount = cleaned.count();
        Dataset<Row> aggregated = TransactionAggregator.aggregate(TransactionTransformer.transform(cleaned));

        assertThat(rawCount).isEqualTo(31);
        assertThat(cleanedCount).isEqualTo(26);
        assertThat(aggregated.count()).isGreaterThan(0);
        assertThat(aggregated.columns()).contains(
                "customer_id", "transaction_date", "currency", "total_amount", "transaction_count", "avg_amount");
    }
}
