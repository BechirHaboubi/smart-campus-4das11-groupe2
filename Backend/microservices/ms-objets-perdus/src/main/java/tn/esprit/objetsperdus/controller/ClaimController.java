
package tn.esprit.objetsperdus.controller;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import tn.esprit.objetsperdus.entity.Claim;
import tn.esprit.objetsperdus.security.CurrentUser;
import tn.esprit.objetsperdus.service.ClaimService;

import java.util.List;

@RestController
@RequestMapping("/api/claims")
public class ClaimController {

    private final ClaimService claimService;

    public ClaimController(ClaimService claimService) {
        this.claimService = claimService;
    }

    // Create a claim: the claimant is the logged-in user (JWT)
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Claim create(@Valid @RequestBody Claim claim, Authentication auth) {
        claim.setClaimantId(CurrentUser.id(auth));
        return claimService.create(claim);
    }

    // Claims I can see: mine, the ones on items I declared (ADMIN: all)
    @GetMapping
    public List<Claim> getAll(Authentication auth) {
        return claimService.findVisible(CurrentUser.id(auth), CurrentUser.isAdmin(auth));
    }

    // Get claim by ID
    @GetMapping("/{id}")
    public Claim getById(@PathVariable String id, Authentication auth) {
        return claimService.findByIdVisible(id, CurrentUser.id(auth), CurrentUser.isAdmin(auth));
    }

    // Get claims by item ID
    @GetMapping("/item/{itemId}")
    public List<Claim> getByItemId(@PathVariable String itemId, Authentication auth) {
        return claimService.findByItemIdVisible(itemId, CurrentUser.id(auth), CurrentUser.isAdmin(auth));
    }

    // Get claims submitted by a user (only yourself, or ADMIN)
    @GetMapping("/claimant/{claimantId}")
    public List<Claim> getByClaimantId(
            @PathVariable String claimantId,
            Authentication auth) {
        return claimService.findByClaimantIdVisible(claimantId, CurrentUser.id(auth), CurrentUser.isAdmin(auth));
    }

    // Approve a claim: the finder of the object or an ADMIN
    @PutMapping("/{id}/approve")
    public Claim approve(@PathVariable String id, Authentication auth) {
        return claimService.approve(id, CurrentUser.id(auth), CurrentUser.isAdmin(auth));
    }

    // Reject a claim: the finder of the object or an ADMIN
    @PutMapping("/{id}/reject")
    public Claim reject(@PathVariable String id, Authentication auth) {
        return claimService.reject(id, CurrentUser.id(auth), CurrentUser.isAdmin(auth));
    }

    // Delete a claim (ADMIN, see SecurityConfig)
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable String id) {
        claimService.delete(id);
    }
}

