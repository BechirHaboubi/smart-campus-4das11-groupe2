package tn.esprit.objetsperdus.controller;

import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import tn.esprit.objetsperdus.entity.Handover;
import tn.esprit.objetsperdus.entity.Item;
import tn.esprit.objetsperdus.entity.ItemStatus;
import tn.esprit.objetsperdus.entity.ItemType;
import tn.esprit.objetsperdus.service.ItemService;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/items")
public class ItemController {

    private final ItemService service;

    @Value("${server.port}")
    private String serverPort;

    public ItemController(ItemService service) {
        this.service = service;
    }

    @GetMapping("/ping")
    public Map<String, String> ping() {
        return Map.of(
                "service", "ms-objets-perdus",
                "status", "UP",
                "instancePort", serverPort,
                "message", "Request routed successfully"
        );
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Item create(@Valid @RequestBody Item item) {
        return service.create(item);
    }

    @GetMapping
    public List<Item> getAll(@RequestParam(required = false) ItemType type,
                             @RequestParam(required = false) ItemStatus status) {
        return service.findAll(type, status);
    }

    @GetMapping("/{id}")
    public Item getById(@PathVariable String id) {
        return service.findById(id);
    }

    @PutMapping("/{id}")
    public Item update(@PathVariable String id, @Valid @RequestBody Item item) {
        return service.update(id, item);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable String id) {
        service.delete(id);
    }

    // Register handover
    @PostMapping("/{id}/handover")
    @ResponseStatus(HttpStatus.CREATED)
    public Item addHandover(
            @PathVariable String id,
            @RequestBody Handover handover) {

        return service.addHandover(id, handover);
    }

    // Get handover
    @GetMapping("/{id}/handover")
    public Handover getHandover(@PathVariable String id) {

        return service.getHandover(id);
    }

    // Delete handover
    @DeleteMapping("/{id}/handover")
    public Item deleteHandover(@PathVariable String id) {

        return service.deleteHandover(id);
    }
}