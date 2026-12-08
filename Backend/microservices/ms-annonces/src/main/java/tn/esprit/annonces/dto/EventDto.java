package tn.esprit.annonces.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.time.LocalDateTime;

@JsonIgnoreProperties(ignoreUnknown = true)
public record EventDto(
        Long id,
        String organizerType,
        Long clubId,
        String organizerId,
        String title,
        String description,
        LocalDateTime dates,
        Integer capacity,
        Long roomId,
        Long reservationId,
        Long resourceId,
        String status
) {
}
