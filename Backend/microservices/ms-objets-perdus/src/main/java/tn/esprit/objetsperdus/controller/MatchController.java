
package tn.esprit.objetsperdus.controller;

import org.springframework.web.bind.annotation.*;

import tn.esprit.objetsperdus.entity.Match;
import tn.esprit.objetsperdus.service.MatchService;

import java.util.List;

@RestController
@RequestMapping("/api/matches")
public class MatchController {

    private final MatchService matchService;

    public MatchController(MatchService matchService) {
        this.matchService = matchService;
    }

    // Find possible matches for an item
    @GetMapping("/{itemId}")
    public List<Match> findMatches(
            @PathVariable String itemId) {

        return matchService.findMatches(itemId);
    }
}
