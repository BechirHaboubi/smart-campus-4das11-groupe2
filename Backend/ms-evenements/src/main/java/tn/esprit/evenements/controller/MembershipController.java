package tn.esprit.evenements.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import tn.esprit.evenements.entity.Membership;
import tn.esprit.evenements.service.MembershipService;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/memberships")
public class MembershipController {

    private final MembershipService membershipService;

    @Autowired
    public MembershipController(MembershipService membershipService) {
        this.membershipService = membershipService;
    }

    // LIST ALL
    @GetMapping
    public List<Membership> list() {
        return membershipService.getAll();
    }

    // GET BY ID
    @GetMapping("/{id}")
    public ResponseEntity<Membership> getById(@PathVariable Long id) {
        return membershipService.getById(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    // GET BY CLUB
    @GetMapping("/club/{clubId}")
    public List<Membership> getByClub(@PathVariable Long clubId) {
        return membershipService.getByClubId(clubId);
    }

    // GET BY USER
    @GetMapping("/user/{userId}")
    public List<Membership> getByUser(@PathVariable String userId) {
        return membershipService.getByUserId(userId);
    }

    // CREATE (request to join a club)
    @PostMapping
    public ResponseEntity<Membership> create(@RequestBody Membership membership,
                                             @RequestParam Long clubId) {
        return ResponseEntity.ok(membershipService.create(membership, clubId));
    }

    // UPDATE
    @PutMapping("/{id}")
    public ResponseEntity<Membership> update(@PathVariable Long id,
                                             @RequestBody Membership updated,
                                             @RequestParam(required = false) Long clubId) {
        return membershipService.update(id, updated, clubId)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    // DELETE
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        membershipService.delete(id);
        return ResponseEntity.noContent().build();
    }

    // PING
    @GetMapping("/ping")
    public Map<String, String> ping() {
        return Map.of(
                "service", "ms-evenements",
                "entity", "Membership",
                "status", "UP"
        );
    }
}
