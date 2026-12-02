package com.datamesh.catalog.domain;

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
@Table(name = "dataset_tags", uniqueConstraints = {
        @UniqueConstraint(name = "uq_dataset_tag", columnNames = {"dataset_id", "tag"})
})
public class DatasetTag extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "dataset_id", nullable = false)
    private Dataset dataset;

    @Column(name = "tag", nullable = false, length = 100)
    private String tag;

    public DatasetTag(String tag) {
        this.tag = tag;
    }
}
