
package tn.esprit.objetsperdus.service;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import tn.esprit.objetsperdus.entity.Item;
import tn.esprit.objetsperdus.entity.ItemType;
import tn.esprit.objetsperdus.entity.ItemStatus;
import tn.esprit.objetsperdus.entity.Match;
import tn.esprit.objetsperdus.producer.ItemEventProducer;
import tn.esprit.objetsperdus.repository.ItemRepository;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Locale;
import java.util.Set;
import java.util.HashSet;
import java.util.stream.Collectors;

@Service
public class MatchService {

    private static final double MINIMUM_SCORE = 0.30;

    private final ItemRepository itemRepository;
    private final ItemEventProducer eventProducer;

    public MatchService(ItemRepository itemRepository, ItemEventProducer eventProducer) {
        this.itemRepository = itemRepository;
        this.eventProducer = eventProducer;
    }

    // Read-only: the matches already stored on the item.
    // Only the person who declared the item and an ADMIN can see them.
    public List<Match> getMatches(String itemId, String userId, boolean admin) {
        Item item = itemRepository.findById(itemId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Item not found: " + itemId
                ));
        if (!admin && !userId.equals(item.getReporterId())) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Matches are visible only to the person who declared the item and to administrators"
            );
        }
        return item.getMatches() == null ? new ArrayList<>() : item.getMatches();
    }

    // 1. Find possible matches for an item (computes, saves and notifies)
    public List<Match> findMatches(String itemId) {

        Item item = itemRepository.findById(itemId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Item not found: " + itemId
                ));

        ItemType oppositeType = item.getType() == ItemType.LOST
                ? ItemType.FOUND
                : ItemType.LOST;

        List<Item> candidates =
                itemRepository.findByTypeAndStatus(oppositeType, ItemStatus.OPEN);

        List<Match> matches = new ArrayList<>();
        List<Item> newMatches = new ArrayList<>();   // candidates matched for the first time
        Map<String, Double> newScores = new HashMap<>();

        for (Item candidate : candidates) {

            if (candidate.getId().equals(item.getId())) {
                continue;
            }

            double score = calculateScore(item, candidate);

            if (score >= MINIMUM_SCORE) {

                double rounded = Math.round(score * 100.0) / 100.0;
                Match match = new Match(candidate.getId(), rounded);
                matches.add(match);

                // Save the match inside the original item (true only if it is new)
                boolean isNew = addMatch(item, match);

                // Save the reverse match inside the candidate
                addMatch(candidate, new Match(item.getId(), rounded));

                candidate.setStatus(ItemStatus.MATCH_PROPOSED);
                itemRepository.save(candidate);

                if (isNew) {
                    newMatches.add(candidate);
                    newScores.put(candidate.getId(), rounded);
                }
            }
        }

        if (!matches.isEmpty()) {
            item.setStatus(ItemStatus.MATCH_PROPOSED);
        }

        itemRepository.save(item);

        // Publish only AFTER everything is saved, and only for new matches
        for (Item candidate : newMatches) {
            Item lost  = item.getType() == ItemType.LOST ? item : candidate;
            Item found = (lost == item) ? candidate : item;
            eventProducer.matchProposed(lost, found, newScores.get(candidate.getId()));
        }

        return matches;
    }

    // 2. Calculate similarity between two items
    private double calculateScore(Item first, Item second) {

        double totalScore = 0;
        double totalWeight = 0;

        // Compare titles and descriptions
        if (first.getTitle() != null &&
                second.getTitle() != null) {

            totalScore += similarity(
                    first.getTitle(),
                    second.getTitle()
            ) * 0.35;

            totalWeight += 0.35;
        }

        if (first.getDescription() != null &&
                second.getDescription() != null) {

            totalScore += similarity(
                    first.getDescription(),
                    second.getDescription()
            ) * 0.30;

            totalWeight += 0.30;
        }

        // Compare categories
        if (first.getCategory() != null &&
                second.getCategory() != null) {

            totalScore += similarity(
                    first.getCategory(),
                    second.getCategory()
            ) * 0.20;

            totalWeight += 0.20;
        }

        // Compare locations
        if (first.getPlaceText() != null &&
                second.getPlaceText() != null) {

            totalScore += similarity(
                    first.getPlaceText(),
                    second.getPlaceText()
            ) * 0.15;

            totalWeight += 0.15;
        }

        if (totalWeight == 0) {
            return 0;
        }

        return totalScore / totalWeight;
    }

    // 3. Calculate text similarity using Jaccard similarity
    private double similarity(String first, String second) {

        Set<String> firstWords = getWords(first);
        Set<String> secondWords = getWords(second);

        if (firstWords.isEmpty() || secondWords.isEmpty()) {
            return 0;
        }

        Set<String> intersection = new HashSet<>(firstWords);
        intersection.retainAll(secondWords);

        Set<String> union = new HashSet<>(firstWords);
        union.addAll(secondWords);

        return (double) intersection.size() / union.size();
    }

    // 4. Normalize text before comparison
    private Set<String> getWords(String text) {

        return Set.of(
                        text.toLowerCase(Locale.ROOT)
                                .replaceAll("[^\\p{L}\\p{N} ]", " ")
                                .trim()
                                .split("\\s+")
                ).stream()
                .filter(word -> !word.isBlank())
                .collect(Collectors.toSet());
    }

    // 5. Add a match without creating duplicates (returns true if it was added)
    private boolean addMatch(Item item, Match newMatch) {

        if (item.getMatches() == null) {
            item.setMatches(new ArrayList<>());
        }

        boolean alreadyExists = item.getMatches()
                .stream()
                .anyMatch(match ->
                        match.getOtherItemId().equals(newMatch.getOtherItemId())
                );

        if (!alreadyExists) {
            item.getMatches().add(newMatch);
        }

        return !alreadyExists;
    }

    public Match createMatch(String lostItemId, String foundItemId) {

        // 1. Check that the IDs are different
        if (lostItemId.equals(foundItemId)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "An item cannot be matched with itself"
            );
        }

        // 2. Retrieve the LOST item
        Item lost = itemRepository.findById(lostItemId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Lost item not found: " + lostItemId
                ));

        // 3. Retrieve the FOUND item
        Item found = itemRepository.findById(foundItemId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Found item not found: " + foundItemId
                ));

        // 4. Check item types
        if (lost.getType() != ItemType.LOST ||
                found.getType() != ItemType.FOUND) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "You must provide one LOST item and one FOUND item"
            );
        }

        // 5. Check that items can be matched
        if ((lost.getStatus() != ItemStatus.OPEN &&
                lost.getStatus() != ItemStatus.MATCH_PROPOSED) ||
                (found.getStatus() != ItemStatus.OPEN &&
                        found.getStatus() != ItemStatus.MATCH_PROPOSED)) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "One or both items cannot be matched in their current status"
            );
        }

        // 6. Check for an existing match
        if (lost.getMatches() != null) {
            for (Match existing : lost.getMatches()) {
                if (foundItemId.equals(existing.getOtherItemId())) {
                    return existing;
                }
            }
        }

        // 7. Calculate similarity score
        double score = calculateScore(lost, found);
        double roundedScore = Math.round(score * 100.0) / 100.0;

        // 8. Create the match in both directions
        Match lostMatch = new Match(foundItemId, roundedScore);
        Match foundMatch = new Match(lostItemId, roundedScore);

        addMatch(lost, lostMatch);
        addMatch(found, foundMatch);

        // 9. Update statuses
        lost.setStatus(ItemStatus.MATCH_PROPOSED);
        found.setStatus(ItemStatus.MATCH_PROPOSED);

        // 10. Save both documents
        itemRepository.save(lost);
        itemRepository.save(found);

        // 11. Send match event
        eventProducer.matchProposed(lost, found, roundedScore);

        return lostMatch;
    }
}
