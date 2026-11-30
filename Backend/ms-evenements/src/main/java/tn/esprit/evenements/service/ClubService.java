package tn.esprit.evenements.service;

import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import org.springframework.stereotype.Service;
import tn.esprit.evenements.entity.Club;
import tn.esprit.evenements.repository.ClubRepository;

import java.util.List;
import java.util.Optional;

@Service
public class ClubService {

    private final ClubRepository repository;

    public ClubService(ClubRepository repository) {
        this.repository = repository;
    }

    // ----- READ (list) ----------------------------------------------------
    @CircuitBreaker(name = "eventCB", fallbackMethod = "fallbackGetAllClubs")
    public List<Club> getAll() {
        return repository.findAll();
    }

    public Optional<Club> getById(Long id) {
        return repository.findById(id);
    }

    // ----- CREATE --------------------------------------------------------
    public Club create(Club club) {
        return repository.save(club);
    }

    // ----- UPDATE --------------------------------------------------------
    public Optional<Club> update(Long id, Club updated) {
        return repository.findById(id).map(existing -> {
            existing.setName(updated.getName());
            existing.setDescription(updated.getDescription());
            existing.setCategory(updated.getCategory());
            existing.setStatus(updated.getStatus());
            return repository.save(existing);
        });
    }

    // ----- DELETE --------------------------------------------------------
    public void delete(Long id) {
        repository.deleteById(id);
    }

    // ----- FALLBACK ------------------------------------------------------
    public List<Club> fallbackGetAllClubs(Throwable t) {
        return List.of();
    }
}
