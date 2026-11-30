package tn.esprit.annonces.service;

import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import org.springframework.stereotype.Service;
import tn.esprit.annonces.entity.Annonce;
import tn.esprit.annonces.repository.AnnonceRepository;
import java.util.List;
import java.util.Optional;

@Service
public class AnnonceService {

    private final AnnonceRepository repository;

    public AnnonceService(AnnonceRepository repository) {
        this.repository = repository;
    }

    // ----- READ (list) ----------------------------------------------------
    @CircuitBreaker(name = "annonceCB", fallbackMethod = "fallbackGetAll")
    public List<Annonce> getAll() {
        return repository.findAll();
    }

    public Optional<Annonce> getById(Long id) {
        return repository.findById(id);
    }

    // ----- CREATE --------------------------------------------------------
    public Annonce create(Annonce annonce) {
        annonce.setId(null);
        return repository.save(annonce);
    }

    // ----- UPDATE --------------------------------------------------------
    public Optional<Annonce> update(Long id, Annonce updated) {
        return repository.findById(id).map(existing -> {
            existing.setTitle(updated.getTitle());
            existing.setDescription(updated.getDescription());
            return repository.save(existing);
        });
    }

    // ----- DELETE --------------------------------------------------------
    public void delete(Long id) {
        repository.deleteById(id);
    }

    // ----- FALLBACK ------------------------------------------------------
    public List<Annonce> fallbackGetAll(Throwable t) {
        return List.of();
    }
}
