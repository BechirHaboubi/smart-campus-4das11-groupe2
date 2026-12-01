package tn.esprit.evenements.service;

import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import org.springframework.stereotype.Service;
import tn.esprit.evenements.entity.Club;
import tn.esprit.evenements.entity.Membership;
import tn.esprit.evenements.entity.enums.MembershipStatus;
import tn.esprit.evenements.repository.ClubRepository;
import tn.esprit.evenements.repository.MembershipRepository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Service
public class MembershipService {

    private final MembershipRepository repository;
    private final ClubRepository clubRepository;

    public MembershipService(MembershipRepository repository, ClubRepository clubRepository) {
        this.repository = repository;
        this.clubRepository = clubRepository;
    }

    // ----- READ ----------------------------------------------------------
    @CircuitBreaker(name = "eventCB", fallbackMethod = "fallbackGetAllMemberships")
    public List<Membership> getAll() {
        return repository.findAll();
    }

    public Optional<Membership> getById(Long id) {
        return repository.findById(id);
    }

    public List<Membership> getByClubId(Long clubId) {
        return repository.findByClub_Id(clubId);
    }

    public List<Membership> getByUserId(String userId) {
        return repository.findByUserId(userId);
    }

    // ----- CREATE (request to join) --------------------------------------
    public Membership create(Membership membership, Long clubId) {
        Club club = clubRepository.findById(clubId)
                .orElseThrow(() -> new RuntimeException("Club not found with id: " + clubId));
        membership.setClub(club);
        membership.setStatus(MembershipStatus.PENDING);
        membership.setRequestedAt(LocalDateTime.now());
        return repository.save(membership);
    }

    // ----- UPDATE --------------------------------------------------------
    public Optional<Membership> update(Long id, Membership updated, Long clubId) {
        return repository.findById(id).map(existing -> {
            existing.setUserId(updated.getUserId());
            existing.setRole(updated.getRole());
            existing.setStatus(updated.getStatus());
            existing.setDecidedAt(updated.getDecidedAt());
            if (clubId != null) {
                Club club = clubRepository.findById(clubId).orElse(null);
                existing.setClub(club);
            }
            return repository.save(existing);
        });
    }

    // ----- DELETE --------------------------------------------------------
    public void delete(Long id) {
        repository.deleteById(id);
    }

    // ----- FALLBACK ------------------------------------------------------
    public List<Membership> fallbackGetAllMemberships(Throwable t) {
        return List.of();
    }
}
