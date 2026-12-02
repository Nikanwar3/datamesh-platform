package com.datamesh.schema.repository;

import com.datamesh.schema.domain.SchemaVersion;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface SchemaVersionRepository extends JpaRepository<SchemaVersion, UUID> {

    List<SchemaVersion> findByDatasetIdOrderByVersionNumberAsc(UUID datasetId);

    Optional<SchemaVersion> findByDatasetIdAndVersionNumber(UUID datasetId, int versionNumber);

    Optional<SchemaVersion> findFirstByDatasetIdOrderByVersionNumberDesc(UUID datasetId);
}
