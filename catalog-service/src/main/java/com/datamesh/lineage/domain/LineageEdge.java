package com.datamesh.lineage.domain;

import com.datamesh.catalog.domain.Dataset;
import com.datamesh.common.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "lineage_edges", uniqueConstraints = {
        @UniqueConstraint(name = "uq_lineage_edge_source_target", columnNames = {"source_dataset_id", "target_dataset_id"})
})
public class LineageEdge extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "source_dataset_id", nullable = false)
    private Dataset sourceDataset;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "target_dataset_id", nullable = false)
    private Dataset targetDataset;

    @Column(name = "job_name", length = 150)
    private String jobName;
}
