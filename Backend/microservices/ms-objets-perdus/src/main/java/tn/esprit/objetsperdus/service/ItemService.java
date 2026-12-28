package tn.esprit.objetsperdus.service;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import tn.esprit.objetsperdus.entity.Item;
import tn.esprit.objetsperdus.entity.ItemStatus;
import tn.esprit.objetsperdus.entity.ItemType;
import tn.esprit.objetsperdus.producer.ItemEventProducer;
import tn.esprit.objetsperdus.repository.ItemRepository;
import tn.esprit.objetsperdus.entity.Handover;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;
import tn.esprit.objetsperdus.entity.Claim;
import tn.esprit.objetsperdus.entity.ClaimStatus;
import tn.esprit.objetsperdus.repository.ClaimRepository;

@Service
public class ItemService {
    private final ItemRepository repository;
    private final ClaimRepository claimRepository;
    private final ItemEventProducer eventProducer;
    private final MatchService matchService;

    public ItemService(ItemRepository repository,
                       ClaimRepository claimRepository,
                       ItemEventProducer eventProducer,
                       MatchService matchService) {
        this.repository = repository;
        this.claimRepository = claimRepository;
        this.eventProducer = eventProducer;
        this.matchService = matchService;
    }

    public Item create(Item item, String reporterId) {
        item.setId(null);
        item.setReporterId(reporterId);
        item.setStatus(ItemStatus.OPEN);
        item.setMatches(new java.util.ArrayList<>());
        item.setHandover(null);
        item.setExpiresAt(LocalDateTime.now().plusDays(30));
        Item saved = repository.save(item);

        // Look for matches as soon as the item is declared. A matching problem
        // must never prevent the declaration itself.
        try {
            matchService.findMatches(saved.getId());
            return repository.findById(saved.getId()).orElse(saved);
        } catch (Exception e) {
            return saved;
        }
    }

    public List<Item> findAll(ItemType type, ItemStatus status, String q, String category,
                              LocalDate from, LocalDate to) {
        List<Item> base;
        if (type != null && status != null) base = repository.findByTypeAndStatus(type, status);
        else if (type != null) base = repository.findByType(type);
        else if (status != null) base = repository.findByStatus(status);
        else base = repository.findAll();

        String needle = q == null ? "" : q.trim().toLowerCase(Locale.ROOT);
        String cat = category == null ? "" : category.trim().toLowerCase(Locale.ROOT);

        return base.stream()
                .filter(i -> needle.isEmpty()
                        || contains(i.getTitle(), needle)
                        || contains(i.getDescription(), needle)
                        || contains(i.getCategory(), needle)
                        || contains(i.getPlaceText(), needle))
                .filter(i -> cat.isEmpty()
                        || (i.getCategory() != null
                        && i.getCategory().trim().toLowerCase(Locale.ROOT).equals(cat)))
                .filter(i -> from == null
                        || (i.getEventDate() != null && !i.getEventDate().isBefore(from)))
                .filter(i -> to == null
                        || (i.getEventDate() != null && !i.getEventDate().isAfter(to)))
                .toList();
    }

    private static boolean contains(String text, String needle) {
        return text != null && text.toLowerCase(Locale.ROOT).contains(needle);
    }

    // Called every hour by ItemExpirationJob
    public int expireOverdueItems() {
        List<Item> overdue = repository.findByStatusInAndExpiresAtBefore(
                List.of(ItemStatus.OPEN, ItemStatus.MATCH_PROPOSED), LocalDateTime.now());
        for (Item item : overdue) {
            item.setStatus(ItemStatus.EXPIRED);
        }
        repository.saveAll(overdue);
        return overdue.size();
    }

    public Item findById(String id) {
        return repository.findById(id).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Item not found: " + id));
    }

    public Item update(String id, Item data, String userId, boolean admin) {
        Item item = findById(id);
        if (!admin && !userId.equals(item.getReporterId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "Only the reporter or an administrator can modify this item");
        }
        item.setType(data.getType());
        item.setTitle(data.getTitle());
        item.setDescription(data.getDescription());
        item.setCategory(data.getCategory());
        item.setAttributes(data.getAttributes());
        item.setPlaceText(data.getPlaceText());
        item.setRoomId(data.getRoomId());
        item.setEventDate(data.getEventDate());
        item.setPhotoRef(data.getPhotoRef());
        item.setVerificationQuestion(data.getVerificationQuestion());
        // only an administrator can force a status
        if (admin && data.getStatus() != null) item.setStatus(data.getStatus());
        return repository.save(item);
    }

    public void delete(String id) {
        repository.delete(findById(id));
    }
    // Register a handover for an item
    public Item addHandover(String itemId, Handover handover) {

        Item item = findById(itemId);

        if (item.getHandover() != null) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "This item already has a handover"
            );
        }

        if (handover.getHandedAt() == null) {
            handover.setHandedAt(LocalDateTime.now());
        }

        item.setHandover(handover);

        Item saved = repository.save(item);

        // Notify the person who reported the item...
        if (saved.getReporterId() != null) {
            eventProducer.itemReturned(saved.getReporterId(), saved);
        }

        // ...and the person whose claim was approved
        for (Claim claim : claimRepository.findByItemIdAndStatus(saved.getId(), ClaimStatus.APPROVED)) {
            if (claim.getClaimantId() != null
                    && !claim.getClaimantId().equals(saved.getReporterId())) {
                eventProducer.itemReturned(claim.getClaimantId(), saved);
            }
        }

        return saved;
    }

    // Get handover of an item
    public Handover getHandover(String itemId) {

        Item item = findById(itemId);

        if (item.getHandover() == null) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "No handover found for this item"
            );
        }

        return item.getHandover();
    }

    // Delete handover
    public Item deleteHandover(String itemId) {

        Item item = findById(itemId);

        item.setHandover(null);

        return repository.save(item);
    }
}