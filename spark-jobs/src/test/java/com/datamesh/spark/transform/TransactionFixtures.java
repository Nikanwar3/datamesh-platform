package com.datamesh.spark.transform;

import org.apache.spark.sql.Dataset;
import org.apache.spark.sql.Row;
import org.apache.spark.sql.RowFactory;
import org.apache.spark.sql.SparkSession;
import org.apache.spark.sql.types.DataTypes;
import org.apache.spark.sql.types.Metadata;
import org.apache.spark.sql.types.StructField;
import org.apache.spark.sql.types.StructType;

import java.util.Arrays;
import java.util.List;

final class TransactionFixtures {

    static final StructType RAW_SCHEMA = new StructType(new StructField[]{
            new StructField("transaction_id", DataTypes.StringType, true, Metadata.empty()),
            new StructField("customer_id", DataTypes.StringType, true, Metadata.empty()),
            new StructField("product_id", DataTypes.StringType, true, Metadata.empty()),
            new StructField("amount", DataTypes.DoubleType, true, Metadata.empty()),
            new StructField("currency", DataTypes.StringType, true, Metadata.empty()),
            new StructField("transaction_ts", DataTypes.StringType, true, Metadata.empty()),
            new StructField("status", DataTypes.StringType, true, Metadata.empty()),
    });

    private TransactionFixtures() {
    }

    static Dataset<Row> raw(SparkSession spark, Object[]... rows) {
        List<Row> rowList = Arrays.stream(rows).map(RowFactory::create).toList();
        return spark.createDataFrame(rowList, RAW_SCHEMA);
    }
}
