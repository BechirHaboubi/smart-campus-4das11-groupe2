package tn.esprit.annonces.config;

import feign.RequestInterceptor;
import feign.Response;
import feign.codec.ErrorDecoder;
import org.springframework.context.annotation.Bean;
import org.springframework.http.HttpHeaders;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import tn.esprit.annonces.exception.RemoteEventNotFoundException;
import tn.esprit.annonces.exception.RemoteServiceUnavailableException;

/**
 * Configuration Feign dédiée au client ms-evenements.
 * Volontairement sans @Configuration pour rester scopée à EventsClient.
 */
public class EventsFeignConfig {

    @Bean
    public RequestInterceptor jwtRelayRequestInterceptor() {
        return template -> {
            Authentication auth = SecurityContextHolder.getContext().getAuthentication();
            if (auth instanceof JwtAuthenticationToken jwtAuth && jwtAuth.getToken() != null) {
                template.header(HttpHeaders.AUTHORIZATION, "Bearer " + jwtAuth.getToken().getTokenValue());
                return;
            }
            if (RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes attrs) {
                String header = attrs.getRequest().getHeader(HttpHeaders.AUTHORIZATION);
                if (header != null && !header.isBlank()) {
                    template.header(HttpHeaders.AUTHORIZATION, header);
                }
            }
        };
    }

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
