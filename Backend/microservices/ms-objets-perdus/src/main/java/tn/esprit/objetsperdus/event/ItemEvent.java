package tn.esprit.objetsperdus.event;

import java.util.Map;

/**
 * Message envelope shared by ALL Smart Campus producers (same shape as ms-reservations,
 * ms-evenements and ms-annonces), so ms-notifications can read every event the same way.
 */
public record ItemEvent(
        String messageId,
        String eventType,
        String entityId,
        String occurredAt,
        String recipientId,
        Map<String, Object> payload) {
}
