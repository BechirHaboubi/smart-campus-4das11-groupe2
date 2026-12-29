package tn.esprit.reservations.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import tn.esprit.reservations.dto.ReservationRequest;
import tn.esprit.reservations.dto.ReservationResponse;
import tn.esprit.reservations.service.ReservationService;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/reservations")
@Tag(name = "Reservations", description = "Gestion des réservations de salles et équipements")
public class ReservationController {

    private final ReservationService service;

    public ReservationController(ReservationService service) {
        this.service = service;
    }

    @PostMapping
    @Operation(summary = "Créer une réservation (STAFF/ADMIN)")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Réservation créée"),
            @ApiResponse(responseCode = "400", description = "Requête invalide (dates, ressource inactive, quantité, capacité ou sourceType)"),
            @ApiResponse(responseCode = "401", description = "JWT manquant ou invalide"),
            @ApiResponse(responseCode = "403", description = "Rôle STAFF ou ADMIN requis"),
            @ApiResponse(responseCode = "404", description = "Ressource introuvable"),
            @ApiResponse(responseCode = "409", description = "Créneau déjà réservé ou quantité indisponible")
    })
    public ResponseEntity<ReservationResponse> create(
            @Valid @RequestBody ReservationRequest req,
            @AuthenticationPrincipal Jwt jwt) {
        String requesterId = (jwt != null && jwt.getSubject() != null && !jwt.getSubject().isBlank())
                ? jwt.getSubject()
                : req.requesterId();
        ReservationRequest effectiveReq = new ReservationRequest(
                requesterId, req.resourceId(), req.quantity(), req.participantCount(),
                req.startDateTime(), req.endDateTime(), req.sourceType(), req.sourceReference());
        ReservationResponse created = service.create(effectiveReq);
        return ResponseEntity.created(URI.create("/api/reservations/" + created.id())).body(created);
    }

    @GetMapping
    @Operation(summary = "Lister les réservations")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Liste des réservations"),
            @ApiResponse(responseCode = "401", description = "JWT manquant ou invalide")
    })
    public List<ReservationResponse> list() {
        return service.findAll();
    }

    @GetMapping("/{id}")
    @Operation(summary = "Consulter une réservation par ID")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Réservation trouvée"),
            @ApiResponse(responseCode = "401", description = "JWT manquant ou invalide"),
            @ApiResponse(responseCode = "404", description = "Réservation introuvable")
    })
    public ReservationResponse get(@PathVariable Long id) {
        return service.findById(id);
    }

    @PostMapping("/{id}/approve")
    @Operation(summary = "Approuver une réservation (ADMIN)")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Réservation approuvée"),
            @ApiResponse(responseCode = "401", description = "JWT manquant ou invalide"),
            @ApiResponse(responseCode = "403", description = "Rôle ADMIN requis"),
            @ApiResponse(responseCode = "404", description = "Réservation introuvable"),
            @ApiResponse(responseCode = "409", description = "Statut non PENDING ou conflit de disponibilité")
    })
    public ReservationResponse approve(@PathVariable Long id) {
        return service.approve(id);
    }

    @PostMapping("/{id}/reject")
    @Operation(summary = "Rejeter une réservation (ADMIN)")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Réservation rejetée"),
            @ApiResponse(responseCode = "401", description = "JWT manquant ou invalide"),
            @ApiResponse(responseCode = "403", description = "Rôle ADMIN requis"),
            @ApiResponse(responseCode = "404", description = "Réservation introuvable"),
            @ApiResponse(responseCode = "409", description = "Seule une réservation PENDING peut être refusée")
    })
    public ReservationResponse reject(@PathVariable Long id) {
        return service.reject(id);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Annuler une réservation (STAFF/ADMIN)")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Réservation annulée"),
            @ApiResponse(responseCode = "401", description = "JWT manquant ou invalide"),
            @ApiResponse(responseCode = "403", description = "Rôle STAFF ou ADMIN requis"),
            @ApiResponse(responseCode = "404", description = "Réservation introuvable"),
            @ApiResponse(responseCode = "409", description = "Réservation déjà rejetée ou annulée")
    })
    public void cancel(@PathVariable Long id) {
        service.cancel(id);
    }
}
