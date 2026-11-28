package tn.esprit.reservations.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/resources")
public class ResourceTestController {

    @GetMapping("/ping")
    public Map<String, String> ping() {
        return Map.of(
                "service", "ms-reservations",
                "status", "UP",
                "message", "Request routed successfully"
        );
    }
}