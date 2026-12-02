package com.datamesh.catalog.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.List;

public record DatasetCreateRequest(
        @NotBlank(message = "name is required")
        @Size(max = 150)
        @Pattern(regexp = "^[a-zA-Z0-9_.-]+$", message = "name may only contain letters, digits, underscore, dot and hyphen")
        String name,

        @NotBlank(message = "namespace is required")
        @Size(max = 150)
        @Pattern(regexp = "^[a-zA-Z0-9_.-]+$", message = "namespace may only contain letters, digits, underscore, dot and hyphen")
        String namespace,

        @Size(max = 2000)
        String description,

        @Size(max = 1000)
        String storageLocation,

        @NotEmpty(message = "at least one owner is required")
        List<@Valid OwnerRequest> owners,

        List<@Pattern(regexp = "^[a-zA-Z0-9_.-]+$") String> tags
) {
}
