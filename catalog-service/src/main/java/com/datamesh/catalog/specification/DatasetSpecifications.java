package com.datamesh.catalog.specification;

import com.datamesh.catalog.domain.Dataset;
import com.datamesh.catalog.domain.DatasetTag;
import com.datamesh.catalog.domain.LifecycleStage;
import com.datamesh.catalog.domain.PublishingStatus;
import org.springframework.data.jpa.domain.Specification;

import java.util.List;

public final class DatasetSpecifications {

    private DatasetSpecifications() {
    }

    public static Specification<Dataset> nameContains(String query) {
        if (query == null || query.isBlank()) {
            return null;
        }
        String like = "%" + query.toLowerCase() + "%";
        return (root, cq, cb) -> cb.or(
                cb.like(cb.lower(root.get("name")), like),
                cb.like(cb.lower(root.get("description")), like)
        );
    }

    public static Specification<Dataset> hasNamespace(String namespace) {
        if (namespace == null || namespace.isBlank()) {
            return null;
        }
        return (root, cq, cb) -> cb.equal(root.get("namespace"), namespace);
    }

    public static Specification<Dataset> hasLifecycleStage(LifecycleStage stage) {
        if (stage == null) {
            return null;
        }
        return (root, cq, cb) -> cb.equal(root.get("lifecycleStage"), stage);
    }

    public static Specification<Dataset> hasPublishingStatus(PublishingStatus status) {
        if (status == null) {
            return null;
        }
        return (root, cq, cb) -> cb.equal(root.get("publishingStatus"), status);
    }

    public static Specification<Dataset> hasOwnerEmail(String ownerEmail) {
        if (ownerEmail == null || ownerEmail.isBlank()) {
            return null;
        }
        return (root, cq, cb) -> {
            cq.distinct(true);
            var join = root.join("owners");
            return cb.equal(join.get("ownerEmail"), ownerEmail);
        };
    }

    public static Specification<Dataset> hasTag(String tag) {
        if (tag == null || tag.isBlank()) {
            return null;
        }
        return (root, cq, cb) -> {
            cq.distinct(true);
            var join = root.<Dataset, DatasetTag>join("tags");
            return cb.equal(join.get("tag"), tag);
        };
    }

    public static Specification<Dataset> all(List<Specification<Dataset>> specs) {
        Specification<Dataset> result = Specification.where(null);
        for (Specification<Dataset> spec : specs) {
            if (spec != null) {
                result = result.and(spec);
            }
        }
        return result;
    }
}
