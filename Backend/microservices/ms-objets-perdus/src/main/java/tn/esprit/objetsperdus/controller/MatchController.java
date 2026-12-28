
package tn.esprit.objetsperdus.controller;

import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import tn.esprit.objetsperdus.entity.Match;
import tn.esprit.objetsperdus.security.CurrentUser;
import tn.esprit.objetsperdus.service.MatchService;

import java.util.List;

@RestController
@RequestMapping("/api/matches")
public class MatchController {

    private final MatchService matchService;

    public MatchController(MatchService matchService) {
        this.matchService = matchService;
    }

    // Matches of an item: read-only, reporter or ADMIN only.
    // They are computed when the item is declared.
    @GetMapping("/{itemId}")
    public List<Match> getMatches(
            @PathVariable String itemId,
            Authentication auth) {

        return matchService.getMatches(itemId, CurrentUser.id(auth), CurrentUser.isAdmin(auth));
    }

    // Manual match (ADMIN, see SecurityConfig)
    @PostMapping
    public Match createMatch(
            @RequestParam String lostItemId,
            @RequestParam String foundItemId) {

        return matchService.createMatch(lostItemId, foundItemId);
    }
}
