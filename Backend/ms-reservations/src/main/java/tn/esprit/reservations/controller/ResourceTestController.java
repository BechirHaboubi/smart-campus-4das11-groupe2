package tn.esprit.reservations.controller;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/resources")
public class ResourceTestController {

    @Value("${server.port}")
    private String serverPort;

    @GetMapping("/ping")
    public Map<String, String> ping() {
        return Map.of(
                "service", "ms-reservations",
                "status", "UP",
                "instancePort", serverPort,
                "message", "Request routed successfully"
        );
    }
}