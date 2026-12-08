package tn.esprit.evenements.dto;

public record ResourceDto(
        Long id,
        String name,
        String type,
        Integer capacity,
        Integer totalQuantity,
        boolean active
) {
}
