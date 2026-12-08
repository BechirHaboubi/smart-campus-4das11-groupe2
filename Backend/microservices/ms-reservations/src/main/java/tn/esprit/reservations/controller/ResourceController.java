package tn.esprit.reservations.controller;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import tn.esprit.reservations.dto.ResourceRequest;
import tn.esprit.reservations.dto.ResourceResponse;
import tn.esprit.reservations.entity.ResourceType;
import tn.esprit.reservations.service.ResourceService;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/resources")
public class ResourceController {
    private final ResourceService service;
    public ResourceController(ResourceService service) { this.service = service; }

    @PostMapping
    public ResponseEntity<ResourceResponse> create(@Valid @RequestBody ResourceRequest req) {
        ResourceResponse created = service.create(req);
        return ResponseEntity.created(URI.create("/api/resources/" + created.id())).body(created);
    }

    @GetMapping
    public List<ResourceResponse> list(@RequestParam(required = false) ResourceType type,
                                       @RequestParam(required = false) Boolean active) {
        return service.list(type, active);
    }

    @GetMapping("/{id}")
    public ResourceResponse get(@PathVariable Long id) { return service.get(id); }

    @PutMapping("/{id}")
    public ResourceResponse update(@PathVariable Long id, @Valid @RequestBody ResourceRequest req) {
        return service.update(id, req);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) { service.deactivate(id); }

    @PatchMapping("/{id}/deactivate")
    public ResourceResponse deactivate(@PathVariable Long id) { return service.setActive(id, false); }

    @PatchMapping("/{id}/activate")
    public ResourceResponse activate(@PathVariable Long id) { return service.setActive(id, true); }
}