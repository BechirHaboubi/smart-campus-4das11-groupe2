package tn.esprit.evenements.consumer;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.rabbitmq.client.Channel;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Service;
import tn.esprit.evenements.config.RabbitMQConfig;
import tn.esprit.evenements.entity.Event;
import tn.esprit.evenements.entity.enums.EventStatus;
import tn.esprit.evenements.repository.EventRepository;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class ReservationEventConsumer {

    private static final Logger log = LoggerFactory.getLogger(ReservationEventConsumer.class);
    private static final ObjectMapper MAPPER = new ObjectMapper();

    private final EventRepository eventRepository;
    private final Set<String> processedMessageIds = ConcurrentHashMap.newKeySet();

    public ReservationEventConsumer(EventRepository eventRepository) {
        this.eventRepository = eventRepository;
    }

    @RabbitListener(queues = RabbitMQConfig.EVENEMENTS_RESERVATIONS_QUEUE, ackMode = "MANUAL")
    public void onReservationDecision(Message message, Channel channel) throws IOException {
        long deliveryTag = message.getMessageProperties().getDeliveryTag();
        try {
            String raw = new String(message.getBody(), StandardCharsets.UTF_8);
            JsonNode root = MAPPER.readTree(raw);
            String messageId = root.path("messageId").asText("");
            String eventType = root.path("eventType").asText("");
            JsonNode payload = root.path("payload");
            String sourceType = payload.path("sourceType").asText("");
            String sourceRef = payload.path("sourceReference").asText("");

            if (!messageId.isEmpty() && !processedMessageIds.add(messageId)) {
                log.info("[ms-evenements] Message déjà traité ignoré : {}", messageId);
                channel.basicAck(deliveryTag, false);
                return;
            }

            if ("EVENT".equals(sourceType) && !sourceRef.isBlank()) {
                Long eventId = Long.valueOf(sourceRef);
                eventRepository.findById(eventId).ifPresent(event -> applyDecision(event, eventType));
            }
            channel.basicAck(deliveryTag, false);
        } catch (Exception ex) {
            log.error("[ms-evenements] Erreur traitement décision réservation : {}", ex.getMessage());
            channel.basicNack(deliveryTag, false, false);
        }
    }

    private void applyDecision(Event event, String eventType) {
        if ("ReservationApproved".equals(eventType)) {
            if (event.getStatus() != EventStatus.CANCELLED
                    && event.getStatus() != EventStatus.COMPLETED
                    && event.getStatus() != EventStatus.PUBLISHED) {
                event.setStatus(EventStatus.PUBLISHED);
                eventRepository.save(event);
                log.info("[ms-evenements] Événement {} passé à PUBLISHED suite à ReservationApproved", event.getId());
            }
        } else if ("ReservationRejected".equals(eventType)) {
            if (event.getStatus() != EventStatus.PUBLISHED
                    && event.getStatus() != EventStatus.CANCELLED
                    && event.getStatus() != EventStatus.COMPLETED
                    && event.getStatus() != EventStatus.DRAFT) {
                event.setStatus(EventStatus.DRAFT);
                eventRepository.save(event);
                log.info("[ms-evenements] Événement {} repassé à DRAFT suite à ReservationRejected", event.getId());
            }
        }
    }
}
