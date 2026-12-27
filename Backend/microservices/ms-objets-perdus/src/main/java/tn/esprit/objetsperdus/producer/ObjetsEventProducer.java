package tn.esprit.objetsperdus.producer;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Service;
import tn.esprit.objetsperdus.config.RabbitMQConfig;
import tn.esprit.objetsperdus.entity.Claim;
import tn.esprit.objetsperdus.entity.Item;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

@Service
public class ObjetsEventProducer {

    private static final Logger log = LoggerFactory.getLogger(ObjetsEventProducer.class);
    private static final ObjectMapper MAPPER = new ObjectMapper();

    private final RabbitTemplate rabbitTemplate;

    public ObjetsEventProducer(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    public void publishMatchProposed(Item item, String matchedItemId, double score) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("itemId", item.getId());
        payload.put("itemTitle", item.getTitle());
        payload.put("matchedItemId", matchedItemId);
        payload.put("score", score);
        send("ItemMatchProposed", RabbitMQConfig.RK_ITEM_MATCH_PROPOSED,
                item.getId(), item.getReporterId(), payload);
    }

    public void publishClaimApproved(Claim claim, Item item) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("claimId", claim.getClaimId());
        payload.put("itemId", item.getId());
        payload.put("itemTitle", item.getTitle());
        payload.put("decidedBy", claim.getDecidedBy());
        send("ClaimApproved", RabbitMQConfig.RK_CLAIM_APPROVED,
                claim.getClaimId(), claim.getClaimantId(), payload);
    }

    private void send(String eventType, String routingKey, String entityId,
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
            log.info("[ms-objets-perdus] Événement publié {} ({}) id={}", eventType, routingKey, entityId);
        } catch (Exception ex) {
            log.warn("[ms-objets-perdus] Impossible de publier {} : {}", eventType, ex.getMessage());
        }
    }
}
