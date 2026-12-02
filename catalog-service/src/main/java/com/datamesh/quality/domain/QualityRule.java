package com.datamesh.quality.domain;

import com.datamesh.catalog.domain.Dataset;
import com.datamesh.common.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "quality_rules")
public class QualityRule extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "dataset_id", nullable = false)
    private Dataset dataset;

    @Enumerated(EnumType.STRING)
    @Column(name = "rule_type", nullable = false, length = 30)
    private QualityRuleType ruleType;

    @Column(name = "column_name", nullable = false, length = 150)
    private String columnName;

    @Column(name = "threshold_value", precision = 38, scale = 6)
    private BigDecimal thresholdValue;

    @Column(name = "mandatory", nullable = false)
    private boolean mandatory;

    @Column(name = "description", length = 500)
    private String description;
}
