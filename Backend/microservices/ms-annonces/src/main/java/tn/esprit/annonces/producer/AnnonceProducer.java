package tn.esprit.annonces.producer;

import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Service;
import tn.esprit.annonces.config.RabbitMQConfig;

@Service
public class AnnonceProducer {

    private final RabbitTemplate rabbitTemplate;

    public AnnonceProducer(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    public void envoyerNotification(String message) {
        rabbitTemplate.convertAndSend(RabbitMQConfig.ANNONCE_QUEUE, message);
        System.out.println("Notification envoyée à RabbitMQ : " + message);
    }
}
