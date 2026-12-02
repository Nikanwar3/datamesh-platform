package com.datamesh.catalog.repository;

import com.datamesh.catalog.domain.Dataset;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.Optional;
import java.util.UUID;

public interface DatasetRepository extends JpaRepository<Dataset, UUID>, JpaSpecificationExecutor<Dataset> {

    boolean existsByNamespaceAndName(String namespace, String name);

    boolean existsByNamespaceAndNameAndIdNot(String namespace, String name, UUID id);

    Optional<Dataset> findByNamespaceAndName(String namespace, String name);

    @EntityGraph(attributePaths = {"owners", "tags"})
    @Override
    Page<Dataset> findAll(org.springframework.data.jpa.domain.Specification<Dataset> spec, Pageable pageable);

    @EntityGraph(attributePaths = {"owners", "tags"})
    @Override
    Optional<Dataset> findById(UUID id);
}
