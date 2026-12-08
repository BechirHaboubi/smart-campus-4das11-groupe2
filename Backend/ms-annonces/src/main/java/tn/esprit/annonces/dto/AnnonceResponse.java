package tn.esprit.annonces.dto;

import tn.esprit.annonces.entity.Annonce;

public record AnnonceResponse(
        Long id,
        String title,
        String description,
        Long eventId,
        EventDto event
) {
    public static AnnonceResponse from(Annonce annonce, EventDto event) {
        return new AnnonceResponse(
                annonce.getId(),
                annonce.getTitle(),
                annonce.getDescription(),
                annonce.getEventId(),
                event
        );
    }
}
