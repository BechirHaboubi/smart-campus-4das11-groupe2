package tn.esprit.reservations.dto;

import tn.esprit.reservations.entity.Reservation;
import tn.esprit.reservations.entity.ReservationStatus;
import tn.esprit.reservations.entity.ResourceType;
import tn.esprit.reservations.entity.SourceType;

import java.time.LocalDateTime;

public record ReservationResponse(
        Long id,
        String requesterId,
        Long resourceId,
        String resourceName,
        ResourceType resourceType,
        Integer quantity,
        Integer participantCount,
        LocalDateTime startDateTime,
        LocalDateTime endDateTime,
        ReservationStatus status,
        SourceType sourceType,
        String sourceReference,
        LocalDateTime createdAt,
        LocalDateTime updatedAt) {

    public static ReservationResponse from(Reservation r) {
        return new ReservationResponse(
                r.getId(),
                r.getRequesterId(),
                r.getResource().getId(),
                r.getResource().getName(),
                r.getResource().getType(),
                r.getQuantity(),
                r.getParticipantCount(),
                r.getStartDateTime(),
                r.getEndDateTime(),
                r.getStatus(),
                r.getSourceType(),
                r.getSourceReference(),
                r.getCreatedAt(),
                r.getUpdatedAt());
    }
}
