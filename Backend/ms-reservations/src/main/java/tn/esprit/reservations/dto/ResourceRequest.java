package tn.esprit.reservations.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import tn.esprit.reservations.entity.ResourceType;

public record ResourceRequest(
        @NotBlank @Size(max = 100) String name,
        @NotNull ResourceType type,
        @Positive Integer capacity,
        @Positive Integer totalQuantity) {

    public ResourceRequest {
        if (type == ResourceType.ROOM && capacity == null) {
            throw new IllegalArgumentException("Capacity is required for ROOM type.");
        }
        if (type == ResourceType.EQUIPMENT && totalQuantity == null) {
            throw new IllegalArgumentException("Total quantity is required for EQUIPMENT type.");
        }
    }
}