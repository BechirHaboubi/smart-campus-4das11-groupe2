
package tn.esprit.objetsperdus.repository;

import org.springframework.data.mongodb.repository.MongoRepository;
import tn.esprit.objetsperdus.entity.Claim;
import tn.esprit.objetsperdus.entity.ClaimStatus;

import java.util.List;

public interface ClaimRepository extends MongoRepository<Claim, String> {

    // Find all claims related to one item
    List<Claim> findByItemId(String itemId);

    // Find all claims submitted by one user
    List<Claim> findByClaimantId(String claimantId);

    // Find claims according to their status
    List<Claim> findByStatus(ClaimStatus status);

    // Find claims for an item with a specific status
    List<Claim> findByItemIdAndStatus(
            String itemId,
            ClaimStatus status
    );
}
