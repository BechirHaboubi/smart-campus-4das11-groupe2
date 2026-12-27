
package tn.esprit.objetsperdus.service;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import tn.esprit.objetsperdus.entity.Claim;
import tn.esprit.objetsperdus.entity.ClaimStatus;
import tn.esprit.objetsperdus.entity.Item;
import tn.esprit.objetsperdus.entity.ItemStatus;

import tn.esprit.objetsperdus.producer.ObjetsEventProducer;
import tn.esprit.objetsperdus.repository.ClaimRepository;
import tn.esprit.objetsperdus.repository.ItemRepository;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class ClaimService {

    private final ClaimRepository claimRepository;
    private final ItemRepository itemRepository;
    private final ObjetsEventProducer eventProducer;

    public ClaimService(
            ClaimRepository claimRepository,
            ItemRepository itemRepository,
            ObjetsEventProducer eventProducer) {

        this.claimRepository = claimRepository;
        this.itemRepository = itemRepository;
        this.eventProducer = eventProducer;
    }

    // 1. Create a new claim
    public Claim create(Claim claim) {

        // Check if the item exists
        Item item = itemRepository.findById(claim.getItemId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Item not found"
                ));

        // Prevent users from claiming their own item
        if (item.getReporterId() != null &&
                item.getReporterId().equals(claim.getClaimantId())) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "You cannot claim your own item"
            );
        }

        // The item must still be available
        if (item.getStatus() == ItemStatus.RETURNED ||
                item.getStatus() == ItemStatus.EXPIRED) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "This item is no longer available"
            );
        }

        claim.setClaimId(null);
        claim.setStatus(ClaimStatus.PENDING);
        claim.setDecidedBy(null);
        claim.setDecidedAt(null);

        Claim savedClaim = claimRepository.save(claim);

        // Update item status
        item.setStatus(ItemStatus.CLAIM_PENDING);
        itemRepository.save(item);

        return savedClaim;
    }

    // 2. Get all claims
    public List<Claim> findAll() {
        return claimRepository.findAll();
    }

    // 3. Get claim by ID
    public Claim findById(String id) {

        return claimRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Claim not found: " + id
                ));
    }

    // 4. Get claims for a specific item
    public List<Claim> findByItemId(String itemId) {

        // Check if item exists
        if (!itemRepository.existsById(itemId)) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Item not found: " + itemId
            );
        }

        return claimRepository.findByItemId(itemId);
    }

    // 5. Get claims submitted by a user
    public List<Claim> findByClaimantId(String claimantId) {

        return claimRepository.findByClaimantId(claimantId);
    }

    // 6. Approve a claim
    public Claim approve(String id, String decidedBy) {

        Claim claim = findById(id);

        if (claim.getStatus() != ClaimStatus.PENDING) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "This claim has already been processed"
            );
        }

        Item item = itemRepository.findById(claim.getItemId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Item not found"
                ));

        claim.setStatus(ClaimStatus.APPROVED);
        claim.setDecidedBy(decidedBy);
        claim.setDecidedAt(LocalDateTime.now());

        // The item has been returned
        item.setStatus(ItemStatus.RETURNED);

        itemRepository.save(item);

        Claim saved = claimRepository.save(claim);
        eventProducer.publishClaimApproved(saved, item);
        return saved;
    }

    // 7. Reject a claim
    public Claim reject(String id, String decidedBy) {

        Claim claim = findById(id);

        if (claim.getStatus() != ClaimStatus.PENDING) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "This claim has already been processed"
            );
        }

        claim.setStatus(ClaimStatus.REJECTED);
        claim.setDecidedBy(decidedBy);
        claim.setDecidedAt(LocalDateTime.now());

        Item item = itemRepository.findById(claim.getItemId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Item not found"
                ));

        // If no other pending claim exists, reopen the item
        List<Claim> pendingClaims =
                claimRepository.findByItemIdAndStatus(
                        claim.getItemId(),
                        ClaimStatus.PENDING
                );

        if (pendingClaims.size() <= 1) {
            item.setStatus(ItemStatus.OPEN);
            itemRepository.save(item);
        }

        return claimRepository.save(claim);
    }

    // 8. Delete a claim
    public void delete(String id) {

        Claim claim = findById(id);

        claimRepository.delete(claim);
    }
}
