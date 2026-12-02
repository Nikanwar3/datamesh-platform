package com.datamesh.catalog.domain;

import com.datamesh.common.BaseEntity;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "datasets", uniqueConstraints = {
        @UniqueConstraint(name = "uq_dataset_namespace_name", columnNames = {"namespace", "name"})
})
public class Dataset extends BaseEntity {

    @Column(nullable = false, length = 150)
    private String name;

    @Column(nullable = false, length = 150)
    private String namespace;

    @Column(length = 2000)
    private String description;

    @Column(name = "storage_location", length = 1000)
    private String storageLocation;

    @Enumerated(EnumType.STRING)
    @Column(name = "lifecycle_stage", nullable = false, length = 30)
    private LifecycleStage lifecycleStage = LifecycleStage.DRAFT;

    @Enumerated(EnumType.STRING)
    @Column(name = "publishing_status", nullable = false, length = 30)
    private PublishingStatus publishingStatus = PublishingStatus.UNPUBLISHED;

    @OneToMany(mappedBy = "dataset", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    private List<DatasetOwner> owners = new ArrayList<>();

    @OneToMany(mappedBy = "dataset", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    @OrderBy("tag asc")
    private List<DatasetTag> tags = new ArrayList<>();

    public void addOwner(DatasetOwner owner) {
        owner.setDataset(this);
        owners.add(owner);
    }

    public void clearOwners() {
        owners.forEach(o -> o.setDataset(null));
        owners.clear();
    }

    public void addTag(DatasetTag tag) {
        tag.setDataset(this);
        tags.add(tag);
    }

    public void clearTags() {
        tags.forEach(t -> t.setDataset(null));
        tags.clear();
    }

    public boolean isPublished() {
        return publishingStatus == PublishingStatus.PUBLISHED;
    }
}
