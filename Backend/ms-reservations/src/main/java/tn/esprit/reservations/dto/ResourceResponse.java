package tn.esprit.reservations.dto;

import tn.esprit.reservations.entity.Resource;
import tn.esprit.reservations.entity.ResourceType;

public record ResourceResponse(Long id, String name, ResourceType type,
                               Integer capacity, Integer totalQuantity, boolean active) {
    public static ResourceResponse from(Resource r) {
        return new ResourceResponse(r.getId(), r.getName(), r.getType(),
                r.getCapacity(), r.getTotalQuantity(), r.isActive());
    }
}