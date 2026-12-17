package tn.esprit.evenements.consumer;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class AnnonceEventConsumerTest {

    @Test
    void recevoirAnnonce_shouldStoreLastReceivedMessage() {
        AnnonceEventConsumer consumer = new AnnonceEventConsumer();
        String payload = "Nouvelle annonce publiée : Conférence IA";

        consumer.recevoirAnnonce(payload);

        assertEquals(payload, consumer.getLastReceivedMessage());
    }
}
