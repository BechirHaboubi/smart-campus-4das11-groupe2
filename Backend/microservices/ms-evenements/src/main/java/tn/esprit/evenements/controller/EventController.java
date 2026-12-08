package tn.esprit.evenements.controller;

import org.springframework.core.env.Environment;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import tn.esprit.evenements.dto.EventResponse;
import tn.esprit.evenements.entity.Event;
import tn.esprit.evenements.service.EventService;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/events")
public class EventController {

    private final EventService eventService;
    private final Environment environment;

    public EventController(
            EventService eventService,
            Environment environment
    ) {
        this.eventService = eventService;
        this.environment = environment;
    }

    @GetMapping
    public List<Event> list() {
        return eventService.getAll();
    }

    @GetMapping("/{id}")
    public ResponseEntity<EventResponse> getById(@PathVariable Long id) {
        return eventService.getByIdEnriched(id)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @GetMapping("/club/{clubId}")
    public List<Event> getByClub(@PathVariable Long clubId) {
        return eventService.getByClubId(clubId);
    }

    @PostMapping
    public ResponseEntity<Event> create(
            @RequestBody Event event,
            @RequestParam(required = false) Long clubId
    ) {
        Event createdEvent = eventService.create(event, clubId);
        return ResponseEntity.ok(createdEvent);
    }

    @PutMapping("/{id}")
    public ResponseEntity<Event> update(
            @PathVariable Long id,
            @RequestBody Event updated,
            @RequestParam(required = false) Long clubId
    ) {
        return eventService.update(id, updated, clubId)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        eventService.delete(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/ping")
    public Map<String, String> ping() {
        return Map.of(
                "service", "ms-evenements",
                "entity", "Event",
                "status", "UP",
                "instancePort", getInstancePort(),
                "message", "Request routed successfully"
        );
    }

    private String getInstancePort() {
        String actualPort = environment.getProperty("local.server.port");

        if (actualPort != null && !actualPort.isBlank()) {
            return actualPort;
        }

        String configuredPort = environment.getProperty("server.port");

        if (configuredPort != null && !configuredPort.isBlank()) {
            return configuredPort;
        }

        return "unknown";
    }
}