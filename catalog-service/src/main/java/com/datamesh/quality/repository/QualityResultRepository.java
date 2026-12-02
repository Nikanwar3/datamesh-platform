package com.datamesh.quality.repository;

import com.datamesh.quality.domain.QualityResult;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface QualityResultRepository extends JpaRepository<QualityResult, UUID> {

    List<QualityResult> findByDatasetIdOrderByCreatedAtDesc(UUID datasetId);

    Optional<QualityResult> findFirstByRuleIdOrderByCreatedAtDesc(UUID ruleId);
}
