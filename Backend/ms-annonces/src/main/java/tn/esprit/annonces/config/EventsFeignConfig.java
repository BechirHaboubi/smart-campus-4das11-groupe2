package tn.esprit.annonces.config;

import feign.Response;
import feign.codec.ErrorDecoder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import tn.esprit.annonces.exception.RemoteEventNotFoundException;
import tn.esprit.annonces.exception.RemoteServiceUnavailableException;

@Configuration
public class EventsFeignConfig {

    @Bean
    public ErrorDecoder eventsErrorDecoder() {
        ErrorDecoder defaultDecoder = new ErrorDecoder.Default();
        return (String methodKey, Response response) -> {
            int status = response.status();
            if (status == 404) {
                return new RemoteEventNotFoundException("Événement introuvable dans ms-evenements");
            }
            if (status >= 500) {
                return new RemoteServiceUnavailableException(
                        "Service ms-evenements indisponible (HTTP " + status + ")");
            }
            return defaultDecoder.decode(methodKey, response);
        };
    }
}
