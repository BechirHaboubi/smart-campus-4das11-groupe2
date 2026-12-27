package tn.esprit.annonces.producer;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Service;
import tn.esprit.annonces.config.RabbitMQConfig;
import tn.esprit.annonces.entity.Annonce;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

@Service
public class AnnonceProducer {

    private static final Logger log = LoggerFactory.getLogger(AnnonceProducer.class);
    private static final ObjectMapper MAPPER = new ObjectMapper();

    private final RabbitTemplate rabbitTemplate;

    public AnnonceProducer(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    public void envoyerNotification(String message) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("message", message);
        sendEnvelope("ContentCreated", null, null, payload);
    }

    public void publishContentCreated(Annonce annonce) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("annonceId", annonce.getId());
        payload.put("title", annonce.getTitle());
        payload.put("eventId", annonce.getEventId());
        sendEnvelope("ContentCreated", String.valueOf(annonce.getId()), null, payload);
    }

    private void sendEnvelope(String eventType, String entityId,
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
            rabbitTemplate.send(RabbitMQConfig.EVENTS_EXCHANGE, RabbitMQConfig.RK_CONTENT_CREATED, new Message(body, props));
            log.info("[ms-annonces] Événement publié {} ({}) id={}", eventType, RabbitMQConfig.RK_CONTENT_CREATED, entityId);
        } catch (Exception ex) {
            log.warn("[ms-annonces] Impossible de publier {} : {}", eventType, ex.getMessage());
        }
    }
}
