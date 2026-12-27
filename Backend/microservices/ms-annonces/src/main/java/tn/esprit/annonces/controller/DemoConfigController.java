package tn.esprit.annonces.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import tn.esprit.annonces.config.DemoConfigProperties;

import java.util.Map;

@RestController
public class DemoConfigController {

    private final DemoConfigProperties demoConfigProperties;

    public DemoConfigController(DemoConfigProperties demoConfigProperties) {
        this.demoConfigProperties = demoConfigProperties;
    }

    @GetMapping("/demo/config-message")
    public Map<String, String> getConfigMessage() {
        return Map.of("message", demoConfigProperties.getMessage());
    }
}
