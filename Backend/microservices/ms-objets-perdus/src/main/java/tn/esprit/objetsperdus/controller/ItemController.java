package tn.esprit.objetsperdus.controller;

import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import tn.esprit.objetsperdus.entity.Handover;
import tn.esprit.objetsperdus.entity.Item;
import tn.esprit.objetsperdus.entity.ItemStatus;
import tn.esprit.objetsperdus.entity.ItemType;
import tn.esprit.objetsperdus.security.CurrentUser;
import tn.esprit.objetsperdus.service.ItemService;

import java.time.LocalDate;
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

    // The reporter is the logged-in user (JWT), whatever the body says
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Item create(@Valid @RequestBody Item item, Authentication auth) {
        return service.create(item, CurrentUser.id(auth));
    }

    // Search: type, status, keyword (q), category and event date range (from / to)
    @GetMapping
    public List<Item> getAll(@RequestParam(required = false) ItemType type,
                             @RequestParam(required = false) ItemStatus status,
                             @RequestParam(required = false) String q,
                             @RequestParam(required = false) String category,
                             @RequestParam(required = false)
                             @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                             @RequestParam(required = false)
                             @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return service.findAll(type, status, q, category, from, to);
    }

    @GetMapping("/{id}")
    public Item getById(@PathVariable String id) {
        return service.findById(id);
    }

    // Only the reporter or an ADMIN can modify an item
    @PutMapping("/{id}")
    public Item update(@PathVariable String id, @Valid @RequestBody Item item, Authentication auth) {
        return service.update(id, item, CurrentUser.id(auth), CurrentUser.isAdmin(auth));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable String id) {
        service.delete(id);
    }

    // Register handover (ADMIN, see SecurityConfig)
    @PostMapping("/{id}/handover")
    @ResponseStatus(HttpStatus.CREATED)
    public Item addHandover(
            @PathVariable String id,
            @RequestBody Handover handover,
            Authentication auth) {

        handover.setHandedBy(CurrentUser.id(auth));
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
