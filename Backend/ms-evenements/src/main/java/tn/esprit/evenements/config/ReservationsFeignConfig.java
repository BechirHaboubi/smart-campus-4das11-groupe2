package tn.esprit.evenements.config;

import feign.Response;
import feign.codec.ErrorDecoder;
import org.springframework.context.annotation.Bean;
import tn.esprit.evenements.exception.RemoteResourceNotFoundException;
import tn.esprit.evenements.exception.RemoteServiceUnavailableException;

/**
 * Configuration Feign dédiée au client ms-reservations.
 * Volontairement sans @Configuration pour rester scopée à ReservationsClient.
 */
public class ReservationsFeignConfig {

    @Bean
    public ErrorDecoder reservationsErrorDecoder() {
        ErrorDecoder defaultDecoder = new ErrorDecoder.Default();
        return (String methodKey, Response response) -> {
            int status = response.status();
            if (status == 404) {
                return new RemoteResourceNotFoundException("Ressource introuvable dans ms-reservations");
            }
            if (status >= 500) {
                return new RemoteServiceUnavailableException(
                        "Service ms-reservations indisponible (HTTP " + status + ")");
            }
            return defaultDecoder.decode(methodKey, response);
        };
    }
}
