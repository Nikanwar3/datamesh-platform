package com.datamesh.catalog.dto;

import com.datamesh.catalog.domain.OwnerType;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record OwnerRequest(
        @NotBlank(message = "ownerName is required") String ownerName,
        @NotBlank(message = "ownerEmail is required") @Email(message = "ownerEmail must be a valid email") String ownerEmail,
        @NotNull(message = "ownerType is required") OwnerType ownerType,
        boolean primary
) {
}
