package tn.esprit.reservations.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/resources")
@Tag(name = "Resources", description = "Gestion des salles et équipements")
public class ResourceTestController {

    @Value("${server.port}")
    private String serverPort;

    @GetMapping("/ping")
    @Operation(summary = "Vérifier le routage vers ms-reservations")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Service joignable via la Gateway"),
            @ApiResponse(responseCode = "401", description = "JWT manquant ou invalide")
    })
    public Map<String, String> ping() {
        return Map.of(
                "service", "ms-reservations",
                "status", "UP",
                "instancePort", serverPort,
                "message", "Request routed successfully"
        );
    }
}