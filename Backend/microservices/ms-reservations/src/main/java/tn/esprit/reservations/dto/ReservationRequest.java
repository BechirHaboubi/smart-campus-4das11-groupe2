package tn.esprit.reservations.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import tn.esprit.reservations.entity.SourceType;

import java.time.LocalDateTime;

public record ReservationRequest(
        @NotBlank @Size(max = 100) String requesterId,
        @NotNull Long resourceId,
        @NotNull @Positive Integer quantity,
        @Positive Integer participantCount,
        @NotNull LocalDateTime startDateTime,
        @NotNull LocalDateTime endDateTime,
        @NotNull SourceType sourceType,
        String sourceReference) {
}
