package com.datamesh.lineage.repository;

import com.datamesh.lineage.domain.LineageEdge;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface LineageEdgeRepository extends JpaRepository<LineageEdge, UUID> {

    List<LineageEdge> findBySourceDatasetId(UUID sourceDatasetId);

    List<LineageEdge> findByTargetDatasetId(UUID targetDatasetId);

    Optional<LineageEdge> findBySourceDatasetIdAndTargetDatasetId(UUID sourceDatasetId, UUID targetDatasetId);

    boolean existsBySourceDatasetIdAndTargetDatasetId(UUID sourceDatasetId, UUID targetDatasetId);
}
