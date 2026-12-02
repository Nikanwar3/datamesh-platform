package com.datamesh.quality.repository;

import com.datamesh.quality.domain.QualityRule;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface QualityRuleRepository extends JpaRepository<QualityRule, UUID> {

    List<QualityRule> findByDatasetId(UUID datasetId);

    List<QualityRule> findByDatasetIdAndMandatoryTrue(UUID datasetId);
}
