package tn.esprit.annonces.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import tn.esprit.annonces.dto.AnnonceResponse;
import tn.esprit.annonces.entity.Annonce;
import tn.esprit.annonces.service.AnnonceService;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/contents")
public class ContentTestController {

    private final AnnonceService annonceService;

    @Value("${server.port}")
    private String serverPort;

    @Autowired
    public ContentTestController(AnnonceService annonceService) {
        this.annonceService = annonceService;
    }

    // LIST ALL
    @GetMapping
    public List<Annonce> list() {
        return annonceService.getAll();
    }

    // GET BY ID
    @GetMapping("/{id}")
    public ResponseEntity<Annonce> getById(@PathVariable Long id) {
        return annonceService.getById(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    // GET ENRICHED BY ID
    @GetMapping("/{id}/details")
    public ResponseEntity<AnnonceResponse> getDetailsById(@PathVariable Long id) {
        return annonceService.getByIdEnriched(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    // CREATE
    @PostMapping
    public ResponseEntity<Annonce> create(@RequestBody Annonce annonce) {
        return ResponseEntity.ok(annonceService.create(annonce));
    }

    // UPDATE
    @PutMapping("/{id}")
    public ResponseEntity<Annonce> update(@PathVariable Long id, @RequestBody Annonce updated) {
        return annonceService.update(id, updated)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    // DELETE
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        annonceService.delete(id);
        return ResponseEntity.noContent().build();
    }

    // PING
    @GetMapping("/ping")
    public Map<String, String> ping() {
        return Map.of(
                "service", "ms-annonces",
                "status", "UP",
                "instancePort", serverPort,
                "message", "Request routed successfully"
        );
    }
}
