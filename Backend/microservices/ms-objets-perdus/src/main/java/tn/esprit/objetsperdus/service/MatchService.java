
package tn.esprit.objetsperdus.service;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import tn.esprit.objetsperdus.entity.Item;
import tn.esprit.objetsperdus.entity.ItemType;
import tn.esprit.objetsperdus.entity.ItemStatus;
import tn.esprit.objetsperdus.entity.Match;
import tn.esprit.objetsperdus.producer.ObjetsEventProducer;
import tn.esprit.objetsperdus.repository.ItemRepository;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.HashSet;
import java.util.stream.Collectors;

@Service
public class MatchService {

    private static final double MINIMUM_SCORE = 0.30;

    private final ItemRepository itemRepository;
    private final ObjetsEventProducer eventProducer;

    public MatchService(ItemRepository itemRepository, ObjetsEventProducer eventProducer) {
        this.itemRepository = itemRepository;
        this.eventProducer = eventProducer;
    }

    // 1. Find possible matches for an item
    public List<Match> findMatches(String itemId) {

        Item item = itemRepository.findById(itemId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Item not found: " + itemId
                ));

        // Get items with the opposite type
        ItemType oppositeType = item.getType() == ItemType.LOST
                ? ItemType.FOUND
                : ItemType.LOST;

        List<Item> candidates =
                itemRepository.findByTypeAndStatus(
                        oppositeType,
                        ItemStatus.OPEN
                );

        List<Match> matches = new ArrayList<>();

        for (Item candidate : candidates) {

            if (candidate.getId().equals(item.getId())) {
                continue;
            }

            // Compare the two items
            double score = calculateScore(item, candidate);

            if (score >= MINIMUM_SCORE) {

                Match match = new Match(
                        candidate.getId(),
                        Math.round(score * 100.0) / 100.0
                );

                matches.add(match);

                // Save the match inside the original item
                addMatch(item, match);

                // Save the reverse match inside the candidate
                addMatch(
                        candidate,
                        new Match(
                                item.getId(),
                                Math.round(score * 100.0) / 100.0
                        )
                );

                candidate.setStatus(ItemStatus.MATCH_PROPOSED);
                itemRepository.save(candidate);
                eventProducer.publishMatchProposed(item, candidate.getId(), match.getScore());
            }
        }

        if (!matches.isEmpty()) {
            item.setStatus(ItemStatus.MATCH_PROPOSED);
        }

        itemRepository.save(item);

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

    // 5. Add a match without creating duplicates
    private void addMatch(Item item, Match newMatch) {

        if (item.getMatches() == null) {
            item.setMatches(new ArrayList<>());
        }

        boolean alreadyExists = item.getMatches()
                .stream()
                .anyMatch(match ->
                        match.getOtherItemId()
                                .equals(newMatch.getOtherItemId())
                );

        if (!alreadyExists) {
            item.getMatches().add(newMatch);
        }
    }
}
