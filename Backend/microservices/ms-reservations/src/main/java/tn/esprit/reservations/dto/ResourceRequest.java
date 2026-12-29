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
}