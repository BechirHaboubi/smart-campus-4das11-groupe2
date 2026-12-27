package tn.esprit.reservations.controller;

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
public class ReservationController {

    private final ReservationService service;

    public ReservationController(ReservationService service) {
        this.service = service;
    }

    @PostMapping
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
    public List<ReservationResponse> list() {
        return service.findAll();
    }

    @GetMapping("/{id}")
    public ReservationResponse get(@PathVariable Long id) {
        return service.findById(id);
    }

    @PostMapping("/{id}/approve")
    public ReservationResponse approve(@PathVariable Long id) {
        return service.approve(id);
    }

    @PostMapping("/{id}/reject")
    public ReservationResponse reject(@PathVariable Long id) {
        return service.reject(id);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void cancel(@PathVariable Long id) {
        service.cancel(id);
    }
}
