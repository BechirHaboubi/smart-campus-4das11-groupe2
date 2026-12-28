package tn.esprit.objetsperdus.producer;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Service;
import tn.esprit.objetsperdus.config.RabbitConfig;
import tn.esprit.objetsperdus.entity.Claim;
import tn.esprit.objetsperdus.entity.Item;
import tn.esprit.objetsperdus.event.ItemEvent;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

@Service
public class ItemEventProducer {

    private static final Logger log = LoggerFactory.getLogger(ItemEventProducer.class);

    private final RabbitTemplate rabbitTemplate;

    public ItemEventProducer(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    /** The person who LOST the object is told that a found object may match. */
    public void matchProposed(Item lost, Item found, double score) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("itemId", lost.getId());
        payload.put("itemTitle", lost.getTitle());
        payload.put("matchedItemId", found.getId());
        payload.put("score", score);
        send(RabbitConfig.RK_MATCH_PROPOSED, "ItemMatchProposed",
                lost.getId(), lost.getReporterId(), payload);
    }

    public void claimApproved(Claim claim, Item item) {
        send(RabbitConfig.RK_CLAIM_APPROVED, "ClaimApproved",
                claim.getClaimId(), claim.getClaimantId(), claimPayload(claim, item));
    }

    public void claimRejected(Claim claim, Item item) {
        send(RabbitConfig.RK_CLAIM_REJECTED, "ClaimRejected",
                claim.getClaimId(), claim.getClaimantId(), claimPayload(claim, item));
    }

    public void itemReturned(String recipientId, Item item) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("itemId", item.getId());
        payload.put("itemTitle", item.getTitle());
        send(RabbitConfig.RK_ITEM_RETURNED, "ItemReturned",
                item.getId(), recipientId, payload);
    }

    private Map<String, Object> claimPayload(Claim claim, Item item) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("claimId", claim.getClaimId());
        payload.put("itemId", item.getId());
        payload.put("itemTitle", item.getTitle());
        payload.put("decidedBy", claim.getDecidedBy());
        return payload;
    }

    private void send(String routingKey, String eventType, String entityId,
                      String recipientId, Map<String, Object> payload) {
        if (recipientId == null || recipientId.isBlank()) {
            log.warn("Skipped {}: no recipient", eventType);
            return;
        }
        ItemEvent event = new ItemEvent(UUID.randomUUID().toString(), eventType, entityId,
                Instant.now().toString(), recipientId, payload);
        try {
            rabbitTemplate.convertAndSend(RabbitConfig.EXCHANGE, routingKey, event, message -> {
                message.getMessageProperties().setMessageId(event.messageId());
                return message;
            });
            log.info("Published {} -> {} (id={})", eventType, routingKey, entityId);
        } catch (Exception e) {
            // Design rule: a broker problem must never break the business operation
            log.warn("RabbitMQ publish failed for {}: {}", eventType, e.getMessage());
        }
    }
}
