package com.datamesh.spark;

import com.datamesh.spark.config.SparkSessionFactory;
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

/**
 * Batch pipeline: reads synthetic transaction records, cleans and transforms them, aggregates
 * daily per-customer spend, and writes the result as an Iceberg table backed by MinIO.
 *
 * Usage: java -jar spark-jobs.jar [inputCsvPath] [outputTable]
 */
public final class TransactionAggregationJob {

    private static final StructType TRANSACTION_SCHEMA = new StructType(new StructField[]{
            new StructField("transaction_id", DataTypes.StringType, true, Metadata.empty()),
            new StructField("customer_id", DataTypes.StringType, true, Metadata.empty()),
            new StructField("product_id", DataTypes.StringType, true, Metadata.empty()),
            new StructField("amount", DataTypes.DoubleType, true, Metadata.empty()),
            new StructField("currency", DataTypes.StringType, true, Metadata.empty()),
            new StructField("transaction_ts", DataTypes.StringType, true, Metadata.empty()),
            new StructField("status", DataTypes.StringType, true, Metadata.empty()),
    });

    public static void main(String[] args) {
        String inputPath = args.length > 0 ? args[0] : "src/main/resources/sample-data/transactions.csv";
        String outputTable = args.length > 1 ? args[1] : "local.analytics.customer_daily_spend";

        SparkSession spark = SparkSessionFactory.create("datamesh-transaction-aggregation");
        try {
            run(spark, inputPath, outputTable);
        } finally {
            spark.stop();
        }
    }

    static void run(SparkSession spark, String inputPath, String outputTable) {
        Dataset<Row> raw = spark.read()
                .option("header", "true")
                .schema(TRANSACTION_SCHEMA)
                .csv(inputPath);
        long rawCount = raw.count();

        Dataset<Row> cleaned = TransactionCleaner.clean(raw);
        long cleanedCount = cleaned.count();

        Dataset<Row> transformed = TransactionTransformer.transform(cleaned);
        Dataset<Row> aggregated = TransactionAggregator.aggregate(transformed);

        System.out.printf("Read %d raw rows, %d survived cleaning (%d dropped as invalid/duplicate)%n",
                rawCount, cleanedCount, rawCount - cleanedCount);
        aggregated.show(50, false);

        writeToIceberg(spark, aggregated, outputTable);
    }

    private static void writeToIceberg(SparkSession spark, Dataset<Row> aggregated, String outputTable) {
        String[] parts = outputTable.split("\\.");
        if (parts.length == 3) {
            spark.sql("CREATE NAMESPACE IF NOT EXISTS " + parts[0] + "." + parts[1]);
        }
        aggregated.writeTo(outputTable).createOrReplace();
        System.out.println("Wrote aggregated results to Iceberg table: " + outputTable);
    }
}
