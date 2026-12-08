package tn.esprit.gateway.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

@RestController
public class FallbackController {

    @RequestMapping("/fallback/reservations")
    public ResponseEntity<Map<String, Object>> reservationsFallback() {
        return buildFallback(
                "ms-reservations",
                "Le service Reservations est temporairement indisponible"
        );
    }

    @RequestMapping("/fallback/events")
    public ResponseEntity<Map<String, Object>> eventsFallback() {
        return buildFallback(
                "ms-evenements",
                "Le service Evenements est temporairement indisponible"
        );
    }

    @RequestMapping("/fallback/contents")
    public ResponseEntity<Map<String, Object>> contentsFallback() {
        return buildFallback(
                "ms-annonces",
                "Le service Annonces est temporairement indisponible"
        );
    }

    @RequestMapping("/fallback/items")
    public ResponseEntity<Map<String, Object>> itemsFallback() {
        return buildFallback(
                "ms-objets-perdus",
                "Le service Objets perdus est temporairement indisponible"
        );
    }

    @RequestMapping("/fallback/notifications")
    public ResponseEntity<Map<String, Object>> notificationsFallback() {
        return buildFallback(
                "ms-notifications",
                "Le service Notifications est temporairement indisponible"
        );
    }

    private ResponseEntity<Map<String, Object>> buildFallback(
            String service,
            String message
    ) {
        Map<String, Object> response = new LinkedHashMap<>();

        response.put("timestamp", LocalDateTime.now());
        response.put(
                "status",
                HttpStatus.SERVICE_UNAVAILABLE.value()
        );
        response.put("error", "Service Unavailable");
        response.put("service", service);
        response.put("message", message);

        return ResponseEntity
                .status(HttpStatus.SERVICE_UNAVAILABLE)
                .body(response);
    }

    @RequestMapping("/fallback/objets-perdus")
    public ResponseEntity<Map<String, Object>> objetsPerdusFallback() {
        Map<String, Object> response = new LinkedHashMap<>();
        response.put("timestamp", LocalDateTime.now());
        response.put("status", HttpStatus.SERVICE_UNAVAILABLE.value());
        response.put("error", "Service Unavailable");
        response.put("service", "ms-objets-perdus");
        response.put("message", "Le service Objets perdus est temporairement indisponible");
        response.put("degraded", true);

        return ResponseEntity
                .status(HttpStatus.SERVICE_UNAVAILABLE)
                .body(response);
    }

    @RequestMapping("/fallback/evenements")
    public ResponseEntity<Map<String, Object>> evenementsFallback() {
        Map<String, Object> response = new LinkedHashMap<>();
        response.put("timestamp", LocalDateTime.now());
        response.put("status", HttpStatus.SERVICE_UNAVAILABLE.value());
        response.put("error", "Service Unavailable");
        response.put("service", "ms-evenements");
        response.put("message", "Le service Evenements est temporairement indisponible");

        return ResponseEntity
                .status(HttpStatus.SERVICE_UNAVAILABLE)
                .body(response);
    }
}