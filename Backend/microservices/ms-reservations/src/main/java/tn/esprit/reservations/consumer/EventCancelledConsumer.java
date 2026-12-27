package tn.esprit.reservations.consumer;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.rabbitmq.client.Channel;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Service;
import tn.esprit.reservations.config.RabbitMQConfig;
import tn.esprit.reservations.entity.Reservation;
import tn.esprit.reservations.entity.ReservationStatus;
import tn.esprit.reservations.entity.SourceType;
import tn.esprit.reservations.repository.ReservationRepository;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class EventCancelledConsumer {

    private static final Logger log = LoggerFactory.getLogger(EventCancelledConsumer.class);
    private static final ObjectMapper MAPPER = new ObjectMapper();

    private final ReservationRepository reservationRepo;
    private final Set<String> processedMessageIds = ConcurrentHashMap.newKeySet();

    public EventCancelledConsumer(ReservationRepository reservationRepo) {
        this.reservationRepo = reservationRepo;
    }

    @RabbitListener(queues = RabbitMQConfig.RESERVATIONS_EVENTS_QUEUE, ackMode = "MANUAL")
    public void onEventCancelled(Message message, Channel channel) throws IOException {
        long deliveryTag = message.getMessageProperties().getDeliveryTag();
        try {
            String raw = new String(message.getBody(), StandardCharsets.UTF_8);
            JsonNode root = MAPPER.readTree(raw);
            String messageId = root.path("messageId").asText("");
            String eventType = root.path("eventType").asText("");
            String entityId = root.path("entityId").asText("");

            if (!messageId.isEmpty() && !processedMessageIds.add(messageId)) {
                log.info("[ms-reservations] Message déjà traité ignoré : {}", messageId);
                channel.basicAck(deliveryTag, false);
                return;
            }

            if ("EventCancelled".equals(eventType) && !entityId.isBlank()) {
                List<Reservation> linked = reservationRepo
                        .findBySourceTypeAndSourceReference(SourceType.EVENT, entityId);
                for (Reservation r : linked) {
                    if (r.getStatus() == ReservationStatus.PENDING
                            || r.getStatus() == ReservationStatus.APPROVED) {
                        r.setStatus(ReservationStatus.CANCELLED);
                        reservationRepo.save(r);
                        log.info("[ms-reservations] Réservation {} annulée suite à EventCancelled ({})",
                                r.getId(), entityId);
                    }
                }
            }
            channel.basicAck(deliveryTag, false);
        } catch (Exception ex) {
            log.error("[ms-reservations] Erreur traitement EventCancelled : {}", ex.getMessage());
            channel.basicNack(deliveryTag, false, false);
        }
    }
}
