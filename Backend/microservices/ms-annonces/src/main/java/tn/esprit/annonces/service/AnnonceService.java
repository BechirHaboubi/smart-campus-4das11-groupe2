package tn.esprit.annonces.service;

import feign.FeignException;
import feign.RetryableException;
import feign.codec.DecodeException;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import tn.esprit.annonces.client.EventsClient;
import tn.esprit.annonces.dto.AnnonceResponse;
import tn.esprit.annonces.dto.EventDto;
import tn.esprit.annonces.entity.Annonce;
import tn.esprit.annonces.exception.RemoteEventNotFoundException;
import tn.esprit.annonces.exception.RemoteResponseException;
import tn.esprit.annonces.exception.RemoteServiceUnavailableException;
import tn.esprit.annonces.producer.AnnonceProducer;
import tn.esprit.annonces.repository.AnnonceRepository;
import java.util.List;
import java.util.Optional;

@Service
public class AnnonceService {

    private static final Logger log = LoggerFactory.getLogger(AnnonceService.class);

    private final AnnonceRepository repository;
    private final EventsClient eventsClient;
    private final AnnonceProducer annonceProducer;

    public AnnonceService(AnnonceRepository repository,
                          EventsClient eventsClient,
                          AnnonceProducer annonceProducer) {
        this.repository = repository;
        this.eventsClient = eventsClient;
        this.annonceProducer = annonceProducer;
    }

    // ----- READ (list) ----------------------------------------------------
    @CircuitBreaker(name = "annonceCB", fallbackMethod = "fallbackGetAll")
    public List<Annonce> getAll() {
        return repository.findAll();
    }

    public Optional<Annonce> getById(Long id) {
        return repository.findById(id);
    }

    public Optional<AnnonceResponse> getByIdEnriched(Long id) {
        return repository.findById(id).map(annonce -> {
            EventDto event = null;
            if (annonce.getEventId() != null) {
                try {
                    event = fetchEvent(annonce.getEventId());
                } catch (RuntimeException ex) {
                    log.warn("Enrichissement événement {} impossible pour l'annonce {}: {}",
                            annonce.getEventId(), id, ex.getMessage());
                }
            }
            return AnnonceResponse.from(annonce, event);
        });
    }

    // ----- CREATE --------------------------------------------------------
    public Annonce create(Annonce annonce) {
        if (annonce.getEventId() != null) {
            fetchEvent(annonce.getEventId());
        }
        annonce.setId(null);
        Annonce saved = repository.save(annonce);
        annonceProducer.publishContentCreated(saved);
        return saved;
    }

    // ----- UPDATE --------------------------------------------------------
    public Optional<Annonce> update(Long id, Annonce updated) {
        return repository.findById(id).map(existing -> {
            if (updated.getEventId() != null) {
                fetchEvent(updated.getEventId());
            }
            existing.setTitle(updated.getTitle());
            existing.setDescription(updated.getDescription());
            existing.setEventId(updated.getEventId());
            return repository.save(existing);
        });
    }

    private EventDto fetchEvent(Long eventId) {
        try {
            EventDto event = eventsClient.getEventById(eventId);
            if (event == null || event.id() == null) {
                throw new RemoteResponseException(
                        "Réponse invalide ou incomplète reçue de ms-evenements");
            }
            return event;
        } catch (RemoteEventNotFoundException | RemoteServiceUnavailableException | RemoteResponseException e) {
            throw e;
        } catch (RetryableException e) {
            throw new RemoteServiceUnavailableException(
                    "Service ms-evenements inaccessible", e);
        } catch (DecodeException e) {
            throw new RemoteResponseException(
                    "Réponse de ms-evenements impossible à décoder", e);
        } catch (FeignException.ServiceUnavailable e) {
            throw new RemoteServiceUnavailableException(
                    "Aucune instance ms-evenements disponible", e);
        } catch (FeignException e) {
            if (e.status() == 401 || e.status() == 403) {
                throw e;
            }
            if (e.status() == 404) {
                throw new RemoteEventNotFoundException(
                        "Événement " + eventId + " introuvable dans ms-evenements");
            }
            if (e.status() == -1 || e.status() >= 500) {
                throw new RemoteServiceUnavailableException(
                        "Service ms-evenements indisponible (HTTP " + e.status() + ")", e);
            }
            throw new RemoteResponseException(
                    "Erreur lors de la lecture de la réponse de ms-evenements (HTTP " + e.status() + ")", e);
        }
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
