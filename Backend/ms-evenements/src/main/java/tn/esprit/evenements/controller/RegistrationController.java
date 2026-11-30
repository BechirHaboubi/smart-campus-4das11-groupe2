package tn.esprit.evenements.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import tn.esprit.evenements.entity.Registration;
import tn.esprit.evenements.service.RegistrationService;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/registrations")
public class RegistrationController {

    private final RegistrationService registrationService;

    @Autowired
    public RegistrationController(RegistrationService registrationService) {
        this.registrationService = registrationService;
    }

    // LIST ALL
    @GetMapping
    public List<Registration> list() {
        return registrationService.getAll();
    }

    // GET BY ID
    @GetMapping("/{id}")
    public ResponseEntity<Registration> getById(@PathVariable Long id) {
        return registrationService.getById(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    // GET BY EVENT
    @GetMapping("/event/{eventId}")
    public List<Registration> getByEvent(@PathVariable Long eventId) {
        return registrationService.getByEventId(eventId);
    }

    // GET BY USER
    @GetMapping("/user/{userId}")
    public List<Registration> getByUser(@PathVariable String userId) {
        return registrationService.getByUserId(userId);
    }

    // CREATE (register for an event)
    @PostMapping
    public ResponseEntity<Registration> create(@RequestBody Registration registration,
                                               @RequestParam Long eventId) {
        return ResponseEntity.ok(registrationService.create(registration, eventId));
    }

    // UPDATE
    @PutMapping("/{id}")
    public ResponseEntity<Registration> update(@PathVariable Long id,
                                               @RequestBody Registration updated,
                                               @RequestParam(required = false) Long eventId) {
        return registrationService.update(id, updated, eventId)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    // DELETE
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        registrationService.delete(id);
        return ResponseEntity.noContent().build();
    }

    // PING
    @GetMapping("/ping")
    public Map<String, String> ping() {
        return Map.of(
                "service", "ms-evenements",
                "entity", "Registration",
                "status", "UP"
        );
    }
}
