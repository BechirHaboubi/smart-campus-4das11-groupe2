package tn.esprit.evenements.dto;

import tn.esprit.evenements.entity.Event;
import tn.esprit.evenements.entity.Registration;
import tn.esprit.evenements.entity.enums.EventStatus;
import tn.esprit.evenements.entity.enums.OrganizerType;

import java.time.LocalDateTime;
import java.util.List;

public record EventResponse(
        Long id,
        OrganizerType organizerType,
        Long clubId,
        String organizerId,
        String title,
        String description,
        LocalDateTime dates,
        Integer capacity,
        Long roomId,
        Long reservationId,
        Long resourceId,
        EventStatus status,
        List<Registration> registrations,
        ResourceDto resource
) {
    public static EventResponse from(Event event, ResourceDto resource) {
        return new EventResponse(
                event.getId(),
                event.getOrganizerType(),
                event.getClubId(),
                event.getOrganizerId(),
                event.getTitle(),
                event.getDescription(),
                event.getDates(),
                event.getCapacity(),
                event.getRoomId(),
                event.getReservationId(),
                event.getResourceId(),
                event.getStatus(),
                event.getRegistrations(),
                resource
        );
    }
}
