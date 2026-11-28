package tn.esprit.annonces.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/contents")
public class ContentTestController {

    @GetMapping("/ping")
    public Map<String, String> ping() {
        return Map.of(
                "service", "ms-annonces",
                "status", "UP",
                "message", "Request routed successfully"
        );
    }
}