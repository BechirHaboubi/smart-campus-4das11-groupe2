package tn.esprit.evenements.consumer;

import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Service;
import tn.esprit.evenements.config.RabbitMQConfig;

@Service
public class AnnonceEventConsumer {

    private String lastReceivedMessage;

    @RabbitListener(queues = RabbitMQConfig.EVENEMENTS_ANNONCES_QUEUE)
    public void recevoirAnnonce(String message) {
        this.lastReceivedMessage = message;
        System.out.println("===========================================");
        System.out.println("  [ms-evenements] MESSAGE RECU DEPUIS ms-annonces");
        System.out.println("===========================================");
        System.out.println(message);
        System.out.println("===========================================");
    }

    public String getLastReceivedMessage() {
        return lastReceivedMessage;
    }
}
