package com.datamesh.quality.engine;

import com.datamesh.quality.domain.QualityCheckStatus;
import com.datamesh.quality.domain.QualityRule;
import com.datamesh.quality.domain.QualityRuleType;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class QualityCheckEngineTest {

    private final QualityCheckEngine engine = new QualityCheckEngine();

    private QualityRule rule(QualityRuleType type, String column, BigDecimal threshold) {
        QualityRule rule = new QualityRule();
        rule.setRuleType(type);
        rule.setColumnName(column);
        rule.setThresholdValue(threshold);
        return rule;
    }

    private Map<String, Object> row(Object... kv) {
        Map<String, Object> map = new LinkedHashMap<>();
        for (int i = 0; i < kv.length; i += 2) {
            map.put((String) kv[i], kv[i + 1]);
        }
        return map;
    }

    @Test
    void notNull_passesWhenNoNulls() {
        QualityRule rule = rule(QualityRuleType.NOT_NULL, "customer_id", null);
        List<Map<String, Object>> records = List.of(row("customer_id", "c1"), row("customer_id", "c2"));

        QualityCheckOutcome outcome = engine.evaluate(rule, records);

        assertThat(outcome.status()).isEqualTo(QualityCheckStatus.PASSED);
        assertThat(outcome.recordsChecked()).isEqualTo(2);
    }

    @Test
    void notNull_failsWhenSomeValuesAreNullOrMissing() {
        QualityRule rule = rule(QualityRuleType.NOT_NULL, "customer_id", null);
        Map<String, Object> missing = new HashMap<>();
        List<Map<String, Object>> records = List.of(row("customer_id", "c1"), row("customer_id", null), missing);

        QualityCheckOutcome outcome = engine.evaluate(rule, records);

        assertThat(outcome.status()).isEqualTo(QualityCheckStatus.FAILED);
        assertThat(outcome.recordsFailed()).isEqualTo(2);
    }

    @Test
    void unique_failsWhenValuesRepeat() {
        QualityRule rule = rule(QualityRuleType.UNIQUE, "email", null);
        List<Map<String, Object>> records = List.of(
                row("email", "a@x.com"), row("email", "b@x.com"), row("email", "a@x.com"));

        QualityCheckOutcome outcome = engine.evaluate(rule, records);

        assertThat(outcome.status()).isEqualTo(QualityCheckStatus.FAILED);
        assertThat(outcome.recordsFailed()).isEqualTo(1);
    }

    @Test
    void unique_passesWhenAllValuesDistinct() {
        QualityRule rule = rule(QualityRuleType.UNIQUE, "email", null);
        List<Map<String, Object>> records = List.of(row("email", "a@x.com"), row("email", "b@x.com"));

        QualityCheckOutcome outcome = engine.evaluate(rule, records);

        assertThat(outcome.status()).isEqualTo(QualityCheckStatus.PASSED);
    }

    @Test
    void greaterThan_failsWhenValuesAtOrBelowThreshold() {
        QualityRule rule = rule(QualityRuleType.GREATER_THAN, "amount", BigDecimal.ZERO);
        List<Map<String, Object>> records = List.of(
                row("amount", 10.0), row("amount", 0.0), row("amount", -5.0));

        QualityCheckOutcome outcome = engine.evaluate(rule, records);

        assertThat(outcome.status()).isEqualTo(QualityCheckStatus.FAILED);
        assertThat(outcome.recordsChecked()).isEqualTo(3);
        assertThat(outcome.recordsFailed()).isEqualTo(2);
    }

    @Test
    void greaterThan_skipsNullValuesRatherThanFailingThem() {
        QualityRule rule = rule(QualityRuleType.GREATER_THAN, "amount", BigDecimal.ZERO);
        List<Map<String, Object>> records = List.of(row("amount", 10.0), row("amount", null));

        QualityCheckOutcome outcome = engine.evaluate(rule, records);

        assertThat(outcome.status()).isEqualTo(QualityCheckStatus.PASSED);
        assertThat(outcome.recordsChecked()).isEqualTo(1);
    }

    @Test
    void greaterThan_withoutThreshold_throwsIllegalState() {
        QualityRule rule = rule(QualityRuleType.GREATER_THAN, "amount", null);
        List<Map<String, Object>> records = List.of(row("amount", 10.0));

        org.junit.jupiter.api.Assertions.assertThrows(IllegalStateException.class,
                () -> engine.evaluate(rule, records));
    }

    @Test
    void duplicate_failsWhenWholeRowsRepeat() {
        QualityRule rule = rule(QualityRuleType.DUPLICATE, "n/a", null);
        List<Map<String, Object>> records = List.of(
                row("id", "1", "amount", 10.0),
                row("id", "1", "amount", 10.0),
                row("id", "2", "amount", 20.0));

        QualityCheckOutcome outcome = engine.evaluate(rule, records);

        assertThat(outcome.status()).isEqualTo(QualityCheckStatus.FAILED);
        assertThat(outcome.recordsFailed()).isEqualTo(1);
    }

    @Test
    void duplicate_passesWhenAllRowsDistinct() {
        QualityRule rule = rule(QualityRuleType.DUPLICATE, "n/a", null);
        List<Map<String, Object>> records = List.of(
                row("id", "1", "amount", 10.0),
                row("id", "2", "amount", 20.0));

        QualityCheckOutcome outcome = engine.evaluate(rule, records);

        assertThat(outcome.status()).isEqualTo(QualityCheckStatus.PASSED);
    }
}
