package tn.esprit.evenements.producer;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Service;
import tn.esprit.evenements.config.RabbitMQConfig;
import tn.esprit.evenements.entity.Event;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

@Service
public class EventProducer {

    private static final Logger log = LoggerFactory.getLogger(EventProducer.class);
    private static final ObjectMapper MAPPER = new ObjectMapper();

    private final RabbitTemplate rabbitTemplate;

    public EventProducer(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    public void envoyerNotification(String message) {
        try {
            Map<String, Object> payload = new LinkedHashMap<>();
            payload.put("message", message);
            sendEnvelope("EventNotification", RabbitMQConfig.RK_EVENT_PUBLISHED, null, null, payload);
        } catch (RuntimeException ex) {
            log.warn("[ms-evenements] Impossible d'envoyer le message à RabbitMQ: {}", ex.getMessage());
        }
    }

    public void publishEventPublished(Event event) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("eventId", event.getId());
        payload.put("title", event.getTitle());
        payload.put("clubId", event.getClubId());
        payload.put("status", event.getStatus() != null ? event.getStatus().name() : null);
        sendEnvelope("EventPublished", RabbitMQConfig.RK_EVENT_PUBLISHED,
                String.valueOf(event.getId()), event.getOrganizerId(), payload);
    }

    public void publishEventCancelled(Long eventId, String title, String organizerId) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("eventId", eventId);
        payload.put("title", title);
        sendEnvelope("EventCancelled", RabbitMQConfig.RK_EVENT_CANCELLED,
                String.valueOf(eventId), organizerId, payload);
    }

    private void sendEnvelope(String eventType, String routingKey, String entityId,
                              String recipientId, Map<String, Object> payload) {
        try {
            Map<String, Object> envelope = new LinkedHashMap<>();
            envelope.put("messageId", UUID.randomUUID().toString());
            envelope.put("eventType", eventType);
            envelope.put("entityId", entityId);
            envelope.put("occurredAt", Instant.now().toString());
            envelope.put("recipientId", recipientId);
            envelope.put("payload", payload);

            byte[] body = MAPPER.writeValueAsString(envelope).getBytes(StandardCharsets.UTF_8);
            MessageProperties props = new MessageProperties();
            props.setContentType(MessageProperties.CONTENT_TYPE_JSON);
            props.setMessageId((String) envelope.get("messageId"));
            rabbitTemplate.send(RabbitMQConfig.EVENTS_EXCHANGE, routingKey, new Message(body, props));
            log.info("[ms-evenements] Événement publié {} ({}) id={}", eventType, routingKey, entityId);
        } catch (Exception ex) {
            log.warn("[ms-evenements] Impossible de publier {} : {}", eventType, ex.getMessage());
        }
    }
}
