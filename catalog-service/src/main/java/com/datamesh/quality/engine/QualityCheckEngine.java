package com.datamesh.quality.engine;

import com.datamesh.quality.domain.QualityRule;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Executes a single {@link QualityRule} against a batch of records (each record a column-name to
 * value map). Each rule type is independent and orthogonal: e.g. GREATER_THAN silently skips null
 * values rather than failing them — null-checking is NOT_NULL's responsibility.
 */
@Component
public class QualityCheckEngine {

    public QualityCheckOutcome evaluate(QualityRule rule, List<Map<String, Object>> records) {
        return switch (rule.getRuleType()) {
            case NOT_NULL -> checkNotNull(rule, records);
            case UNIQUE -> checkUnique(rule, records);
            case GREATER_THAN -> checkGreaterThan(rule, records);
            case DUPLICATE -> checkDuplicate(records);
        };
    }

    private QualityCheckOutcome checkNotNull(QualityRule rule, List<Map<String, Object>> records) {
        long checked = records.size();
        long failed = records.stream().filter(r -> r.get(rule.getColumnName()) == null).count();
        return failed == 0
                ? QualityCheckOutcome.passed(checked, "All " + checked + " records have a non-null value for '" + rule.getColumnName() + "'")
                : QualityCheckOutcome.failed(checked, failed, failed + " of " + checked + " records have a null value for '" + rule.getColumnName() + "'");
    }

    private QualityCheckOutcome checkUnique(QualityRule rule, List<Map<String, Object>> records) {
        long checked = records.size();
        List<Object> values = records.stream()
                .map(r -> r.get(rule.getColumnName()))
                .filter(v -> v != null)
                .toList();
        Map<Object, Long> counts = values.stream()
                .collect(Collectors.groupingBy(v -> v, Collectors.counting()));
        long distinctValues = counts.size();
        long failed = values.size() - distinctValues;
        return failed == 0
                ? QualityCheckOutcome.passed(checked, "All values for '" + rule.getColumnName() + "' are unique")
                : QualityCheckOutcome.failed(checked, failed, failed + " duplicate value(s) found for '" + rule.getColumnName() + "'");
    }

    private QualityCheckOutcome checkGreaterThan(QualityRule rule, List<Map<String, Object>> records) {
        BigDecimal threshold = rule.getThresholdValue();
        if (threshold == null) {
            throw new IllegalStateException("GREATER_THAN rule for column '" + rule.getColumnName() + "' has no thresholdValue configured");
        }
        List<BigDecimal> values = records.stream()
                .map(r -> r.get(rule.getColumnName()))
                .filter(v -> v != null)
                .map(this::toBigDecimal)
                .toList();
        long checked = values.size();
        long failed = values.stream().filter(v -> v.compareTo(threshold) <= 0).count();
        return failed == 0
                ? QualityCheckOutcome.passed(checked, "All " + checked + " values for '" + rule.getColumnName() + "' are greater than " + threshold)
                : QualityCheckOutcome.failed(checked, failed, failed + " of " + checked + " values for '" + rule.getColumnName() + "' are not greater than " + threshold);
    }

    private QualityCheckOutcome checkDuplicate(List<Map<String, Object>> records) {
        long checked = records.size();
        long distinctRows = records.stream().distinct().count();
        long failed = checked - distinctRows;
        return failed == 0
                ? QualityCheckOutcome.passed(checked, "No duplicate records found among " + checked + " records")
                : QualityCheckOutcome.failed(checked, failed, failed + " duplicate record(s) found among " + checked + " records");
    }

    private BigDecimal toBigDecimal(Object value) {
        if (value instanceof BigDecimal bd) {
            return bd;
        }
        if (value instanceof Number n) {
            return new BigDecimal(n.toString());
        }
        return new BigDecimal(value.toString());
    }
}
