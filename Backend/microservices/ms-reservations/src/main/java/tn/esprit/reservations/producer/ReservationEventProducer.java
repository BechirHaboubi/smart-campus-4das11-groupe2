package tn.esprit.reservations.producer;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Service;
import tn.esprit.reservations.config.RabbitMQConfig;
import tn.esprit.reservations.entity.Reservation;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

@Service
public class ReservationEventProducer {

    private static final Logger log = LoggerFactory.getLogger(ReservationEventProducer.class);
    private static final ObjectMapper MAPPER = new ObjectMapper();

    private final RabbitTemplate rabbitTemplate;

    public ReservationEventProducer(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    public void publishApproved(Reservation reservation) {
        publish("ReservationApproved", RabbitMQConfig.RK_RESERVATION_APPROVED, reservation);
    }

    public void publishRejected(Reservation reservation) {
        publish("ReservationRejected", RabbitMQConfig.RK_RESERVATION_REJECTED, reservation);
    }

    private void publish(String eventType, String routingKey, Reservation reservation) {
        try {
            Map<String, Object> payload = new LinkedHashMap<>();
            payload.put("reservationId", reservation.getId());
            payload.put("resourceId", reservation.getResource().getId());
            payload.put("resourceName", reservation.getResource().getName());
            payload.put("status", reservation.getStatus().name());
            payload.put("sourceType", reservation.getSourceType().name());
            payload.put("sourceReference", reservation.getSourceReference());

            Map<String, Object> envelope = new LinkedHashMap<>();
            envelope.put("messageId", UUID.randomUUID().toString());
            envelope.put("eventType", eventType);
            envelope.put("entityId", String.valueOf(reservation.getId()));
            envelope.put("occurredAt", Instant.now().toString());
            envelope.put("recipientId", reservation.getRequesterId());
            envelope.put("payload", payload);

            byte[] body = MAPPER.writeValueAsString(envelope).getBytes(StandardCharsets.UTF_8);
            MessageProperties props = new MessageProperties();
            props.setContentType(MessageProperties.CONTENT_TYPE_JSON);
            props.setMessageId((String) envelope.get("messageId"));
            rabbitTemplate.send(RabbitMQConfig.EVENTS_EXCHANGE, routingKey, new Message(body, props));
            log.info("[ms-reservations] Événement publié {} ({}) id={}", eventType, routingKey, reservation.getId());
        } catch (Exception ex) {
            log.warn("[ms-reservations] Impossible de publier {} : {}", eventType, ex.getMessage());
        }
    }
}
