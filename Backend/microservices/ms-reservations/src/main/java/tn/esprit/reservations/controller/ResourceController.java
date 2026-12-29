package tn.esprit.reservations.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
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
@Tag(name = "Resources", description = "Gestion des salles et équipements")
public class ResourceController {
    private final ResourceService service;
    public ResourceController(ResourceService service) { this.service = service; }

    @PostMapping
    @Operation(summary = "Créer une ressource (ADMIN)")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Ressource créée"),
            @ApiResponse(responseCode = "400", description = "Requête invalide (validation ou incohérence type/capacité/quantité)"),
            @ApiResponse(responseCode = "401", description = "JWT manquant ou invalide"),
            @ApiResponse(responseCode = "403", description = "Rôle ADMIN requis"),
            @ApiResponse(responseCode = "409", description = "Ressource déjà existante (même nom et type)")
    })
    public ResponseEntity<ResourceResponse> create(@Valid @RequestBody ResourceRequest req) {
        ResourceResponse created = service.create(req);
        return ResponseEntity.created(URI.create("/api/resources/" + created.id())).body(created);
    }

    @GetMapping
    @Operation(summary = "Lister les ressources")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Liste des ressources"),
            @ApiResponse(responseCode = "401", description = "JWT manquant ou invalide")
    })
    public List<ResourceResponse> list(@RequestParam(required = false) ResourceType type,
                                       @RequestParam(required = false) Boolean active) {
        return service.list(type, active);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Consulter une ressource par ID")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Ressource trouvée"),
            @ApiResponse(responseCode = "401", description = "JWT manquant ou invalide"),
            @ApiResponse(responseCode = "404", description = "Ressource introuvable")
    })
    public ResourceResponse get(@PathVariable Long id) { return service.get(id); }

    @PutMapping("/{id}")
    @Operation(summary = "Modifier une ressource (ADMIN)")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Ressource mise à jour"),
            @ApiResponse(responseCode = "400", description = "Requête invalide (validation ou incohérence type/capacité/quantité)"),
            @ApiResponse(responseCode = "401", description = "JWT manquant ou invalide"),
            @ApiResponse(responseCode = "403", description = "Rôle ADMIN requis"),
            @ApiResponse(responseCode = "404", description = "Ressource introuvable"),
            @ApiResponse(responseCode = "409", description = "Conflit de nom/type avec une autre ressource")
    })
    public ResourceResponse update(@PathVariable Long id, @Valid @RequestBody ResourceRequest req) {
        return service.update(id, req);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Désactiver/supprimer une ressource (ADMIN)")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Ressource désactivée"),
            @ApiResponse(responseCode = "401", description = "JWT manquant ou invalide"),
            @ApiResponse(responseCode = "403", description = "Rôle ADMIN requis"),
            @ApiResponse(responseCode = "404", description = "Ressource introuvable")
    })
    public void delete(@PathVariable Long id) { service.deactivate(id); }

    @PatchMapping("/{id}/deactivate")
    @Operation(summary = "Désactiver une ressource (ADMIN)")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Ressource désactivée"),
            @ApiResponse(responseCode = "401", description = "JWT manquant ou invalide"),
            @ApiResponse(responseCode = "403", description = "Rôle ADMIN requis"),
            @ApiResponse(responseCode = "404", description = "Ressource introuvable")
    })
    public ResourceResponse deactivate(@PathVariable Long id) { return service.setActive(id, false); }

    @PatchMapping("/{id}/activate")
    @Operation(summary = "Activer une ressource (ADMIN)")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Ressource activée"),
            @ApiResponse(responseCode = "401", description = "JWT manquant ou invalide"),
            @ApiResponse(responseCode = "403", description = "Rôle ADMIN requis"),
            @ApiResponse(responseCode = "404", description = "Ressource introuvable")
    })
    public ResourceResponse activate(@PathVariable Long id) { return service.setActive(id, true); }
}