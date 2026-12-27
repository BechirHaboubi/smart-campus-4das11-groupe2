
package tn.esprit.objetsperdus.controller;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import tn.esprit.objetsperdus.entity.Claim;
import tn.esprit.objetsperdus.service.ClaimService;

import java.util.List;

@RestController
@RequestMapping("/api/claims")
public class ClaimController {

    private final ClaimService claimService;

    public ClaimController(ClaimService claimService) {
        this.claimService = claimService;
    }

    // Create a claim
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Claim create(@Valid @RequestBody Claim claim) {
        return claimService.create(claim);
    }

    // Get all claims
    @GetMapping
    public List<Claim> getAll() {
        return claimService.findAll();
    }

    // Get claim by ID
    @GetMapping("/{id}")
    public Claim getById(@PathVariable String id) {
        return claimService.findById(id);
    }

    // Get claims by item ID
    @GetMapping("/item/{itemId}")
    public List<Claim> getByItemId(@PathVariable String itemId) {
        return claimService.findByItemId(itemId);
    }

    // Get claims submitted by a user
    @GetMapping("/claimant/{claimantId}")
    public List<Claim> getByClaimantId(
            @PathVariable String claimantId) {
        return claimService.findByClaimantId(claimantId);
    }

    // Approve a claim
    @PutMapping("/{id}/approve")
    public Claim approve(
            @PathVariable String id,
            @Valid @RequestBody DecisionRequest request,
            @AuthenticationPrincipal Jwt jwt) {
        String decidedBy = (jwt != null && jwt.getSubject() != null && !jwt.getSubject().isBlank())
                ? jwt.getSubject()
                : request.decidedBy();
        return claimService.approve(id, decidedBy);
    }

    // Reject a claim
    @PutMapping("/{id}/reject")
    public Claim reject(
            @PathVariable String id,
            @Valid @RequestBody DecisionRequest request,
            @AuthenticationPrincipal Jwt jwt) {
        String decidedBy = (jwt != null && jwt.getSubject() != null && !jwt.getSubject().isBlank())
                ? jwt.getSubject()
                : request.decidedBy();
        return claimService.reject(id, decidedBy);
    }

    // Delete a claim
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable String id) {
        claimService.delete(id);
    }

    public record DecisionRequest(
            @NotBlank String decidedBy
    ) {}
}
