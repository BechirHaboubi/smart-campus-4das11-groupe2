
package tn.esprit.objetsperdus.service;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import tn.esprit.objetsperdus.entity.Claim;
import tn.esprit.objetsperdus.entity.ClaimStatus;
import tn.esprit.objetsperdus.entity.Item;
import tn.esprit.objetsperdus.entity.ItemStatus;

import tn.esprit.objetsperdus.producer.ItemEventProducer;
import tn.esprit.objetsperdus.repository.ClaimRepository;
import tn.esprit.objetsperdus.repository.ItemRepository;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;



@Service
public class ClaimService {

    private final ClaimRepository claimRepository;
    private final ItemRepository itemRepository;
    private final ItemEventProducer eventProducer;

    public ClaimService(
            ClaimRepository claimRepository,
            ItemRepository itemRepository,
            ItemEventProducer eventProducer) {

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

        // Only a FOUND object can be claimed (by its owner)
        if (item.getType() != tn.esprit.objetsperdus.entity.ItemType.FOUND) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Only a found item can be claimed"
            );
        }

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

    // ---- Visibility rules --------------------------------------------------
    // A claim is visible to: its claimant, the person who declared the item, and ADMIN.

    // All claims the user is allowed to see
    public List<Claim> findVisible(String userId, boolean admin) {
        if (admin) {
            return claimRepository.findAll();
        }
        List<Claim> result = new ArrayList<>(claimRepository.findByClaimantId(userId));
        for (Item mine : itemRepository.findByReporterId(userId)) {
            for (Claim claim : claimRepository.findByItemId(mine.getId())) {
                if (!userId.equals(claim.getClaimantId())) {
                    result.add(claim);
                }
            }
        }
        return result;
    }

    public Claim findByIdVisible(String id, String userId, boolean admin) {
        Claim claim = findById(id);
        if (!admin && !userId.equals(claim.getClaimantId())) {
            Item item = itemRepository.findById(claim.getItemId()).orElse(null);
            if (item == null || !userId.equals(item.getReporterId())) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You cannot see this claim");
            }
        }
        return claim;
    }

    public List<Claim> findByItemIdVisible(String itemId, String userId, boolean admin) {
        Item item = itemRepository.findById(itemId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Item not found: " + itemId
                ));
        List<Claim> claims = claimRepository.findByItemId(itemId);
        if (admin || userId.equals(item.getReporterId())) {
            return claims;
        }
        return claims.stream().filter(c -> userId.equals(c.getClaimantId())).toList();
    }

    public List<Claim> findByClaimantIdVisible(String claimantId, String userId, boolean admin) {
        if (!admin && !userId.equals(claimantId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You can only see your own claims");
        }
        return claimRepository.findByClaimantId(claimantId);
    }

    // ---- Decisions: the finder of the object or an ADMIN -------------------

    private void requireDecider(Item item, String userId, boolean admin) {
        if (!admin && !userId.equals(item.getReporterId())) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Only the person who found the item or an administrator can decide on a claim"
            );
        }
    }

    // 6. Approve a claim
    public Claim approve(String id, String userId, boolean admin) {

        Claim claim = findById(id);

        Item item = itemRepository.findById(claim.getItemId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Item not found"
                ));

        requireDecider(item, userId, admin);

        if (claim.getStatus() != ClaimStatus.PENDING) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "This claim has already been processed"
            );
        }

        claim.setStatus(ClaimStatus.APPROVED);
        claim.setDecidedBy(userId);
        claim.setDecidedAt(LocalDateTime.now());

        // The item has been returned
        item.setStatus(ItemStatus.RETURNED);

        itemRepository.save(item);

        Claim saved = claimRepository.save(claim);
        eventProducer.claimApproved(saved, item);
        return saved;
    }

    // 7. Reject a claim
    public Claim reject(String id, String userId, boolean admin) {

        Claim claim = findById(id);

        Item item = itemRepository.findById(claim.getItemId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Item not found"
                ));

        requireDecider(item, userId, admin);

        if (claim.getStatus() != ClaimStatus.PENDING) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "This claim has already been processed"
            );
        }

        claim.setStatus(ClaimStatus.REJECTED);
        claim.setDecidedBy(userId);
        claim.setDecidedAt(LocalDateTime.now());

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
        Claim saved = claimRepository.save(claim);
        eventProducer.claimRejected(saved, item);
        return saved;
    }

    // 8. Delete a claim
    public void delete(String id) {

        Claim claim = findById(id);

        claimRepository.delete(claim);
    }
}
