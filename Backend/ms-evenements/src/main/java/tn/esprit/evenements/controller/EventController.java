package tn.esprit.evenements.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import tn.esprit.evenements.entity.Event;
import tn.esprit.evenements.service.EventService;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/events")
public class EventController {

    private final EventService eventService;

    @Autowired
    public EventController(EventService eventService) {
        this.eventService = eventService;
    }

    // LIST ALL
    @GetMapping
    public List<Event> list() {
        return eventService.getAll();
    }

    // GET BY ID
    @GetMapping("/{id}")
    public ResponseEntity<Event> getById(@PathVariable Long id) {
        return eventService.getById(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    // GET BY CLUB
    @GetMapping("/club/{clubId}")
    public List<Event> getByClub(@PathVariable Long clubId) {
        return eventService.getByClubId(clubId);
    }

    // CREATE
    @PostMapping
    public ResponseEntity<Event> create(@RequestBody Event event,
                                        @RequestParam(required = false) Long clubId) {
        return ResponseEntity.ok(eventService.create(event, clubId));
    }

    // UPDATE
    @PutMapping("/{id}")
    public ResponseEntity<Event> update(@PathVariable Long id,
                                        @RequestBody Event updated,
                                        @RequestParam(required = false) Long clubId) {
        return eventService.update(id, updated, clubId)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    // DELETE
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        eventService.delete(id);
        return ResponseEntity.noContent().build();
    }

    // PING
    @GetMapping("/ping")
    public Map<String, String> ping() {
        return Map.of(
                "service", "ms-evenements",
                "entity", "Event",
                "status", "UP",
                "message", "Request routed successfully"
        );
    }
}
