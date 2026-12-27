package tn.esprit.evenements.config;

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
import tn.esprit.evenements.exception.RemoteResourceNotFoundException;
import tn.esprit.evenements.exception.RemoteServiceUnavailableException;

/**
 * Configuration Feign dédiée au client ms-reservations.
 * Volontairement sans @Configuration pour rester scopée à ReservationsClient.
 */
public class ReservationsFeignConfig {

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
