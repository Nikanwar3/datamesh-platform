package com.datamesh.pipeline.repository;

import com.datamesh.pipeline.domain.PipelineRun;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface PipelineRunRepository extends JpaRepository<PipelineRun, UUID> {

    Optional<PipelineRun> findByRunId(UUID runId);

    Page<PipelineRun> findByJobNamespaceAndJobName(String jobNamespace, String jobName, Pageable pageable);
}
