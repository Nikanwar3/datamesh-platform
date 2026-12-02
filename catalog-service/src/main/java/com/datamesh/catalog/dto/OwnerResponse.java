package com.datamesh.catalog.dto;

import com.datamesh.catalog.domain.OwnerType;

import java.util.UUID;

public record OwnerResponse(
        UUID id,
        String ownerName,
        String ownerEmail,
        OwnerType ownerType,
        boolean primary
) {
}
