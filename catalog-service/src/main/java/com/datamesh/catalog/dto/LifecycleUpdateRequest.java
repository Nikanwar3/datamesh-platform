package com.datamesh.catalog.dto;

import com.datamesh.catalog.domain.LifecycleStage;
import jakarta.validation.constraints.NotNull;

public record LifecycleUpdateRequest(
        @NotNull(message = "lifecycleStage is required") LifecycleStage lifecycleStage
) {
}
