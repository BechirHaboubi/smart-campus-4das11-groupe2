package tn.esprit.evenements.producer;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Service;
import tn.esprit.evenements.config.RabbitMQConfig;

@Service
public class EventProducer {

    private static final Logger log = LoggerFactory.getLogger(EventProducer.class);

    private final RabbitTemplate rabbitTemplate;

    public EventProducer(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    public void envoyerNotification(String message) {
        try {
            rabbitTemplate.convertAndSend(RabbitMQConfig.EVENEMENT_QUEUE, message);
            log.info("[ms-evenements] Message envoyé à RabbitMQ ({}): {}", RabbitMQConfig.EVENEMENT_QUEUE, message);
        } catch (RuntimeException ex) {
            log.warn("[ms-evenements] Impossible d'envoyer le message à RabbitMQ: {}", ex.getMessage());
        }
    }
}
