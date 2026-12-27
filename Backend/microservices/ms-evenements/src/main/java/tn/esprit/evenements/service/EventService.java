package tn.esprit.evenements.service;

import feign.FeignException;
import feign.RetryableException;
import feign.codec.DecodeException;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import tn.esprit.evenements.client.ReservationsClient;
import tn.esprit.evenements.dto.EventResponse;
import tn.esprit.evenements.dto.ResourceDto;
import tn.esprit.evenements.entity.Club;
import tn.esprit.evenements.entity.Event;
import tn.esprit.evenements.entity.enums.EventStatus;
import tn.esprit.evenements.exception.RemoteResourceNotFoundException;
import tn.esprit.evenements.exception.RemoteResponseException;
import tn.esprit.evenements.exception.RemoteServiceUnavailableException;
import tn.esprit.evenements.exception.ResourceNotAvailableException;
import tn.esprit.evenements.producer.EventProducer;
import tn.esprit.evenements.repository.ClubRepository;
import tn.esprit.evenements.repository.EventRepository;

import java.util.List;
import java.util.Optional;

@Service
public class EventService {

    private static final Logger log = LoggerFactory.getLogger(EventService.class);

    private final EventRepository repository;
    private final ClubRepository clubRepository;
    private final ReservationsClient reservationsClient;
    private final EventProducer eventProducer;

    public EventService(EventRepository repository,
                        ClubRepository clubRepository,
                        ReservationsClient reservationsClient,
                        EventProducer eventProducer) {
        this.repository = repository;
        this.clubRepository = clubRepository;
        this.reservationsClient = reservationsClient;
        this.eventProducer = eventProducer;
    }

    // ----- READ (list) ----------------------------------------------------
    @CircuitBreaker(name = "eventCB", fallbackMethod = "fallbackGetAllEvents")
    public List<Event> getAll() {
        return repository.findAll();
    }

    public Optional<Event> getById(Long id) {
        return repository.findById(id);
    }

    public Optional<EventResponse> getByIdEnriched(Long id) {
        return repository.findById(id).map(event -> {
            ResourceDto resource = null;
            if (event.getResourceId() != null) {
                try {
                    resource = fetchResource(event.getResourceId());
                } catch (RuntimeException ex) {
                    log.warn("Enrichissement ressource {} impossible pour l'événement {}: {}",
                            event.getResourceId(), id, ex.getMessage());
                }
            }
            return EventResponse.from(event, resource);
        });
    }

    public List<Event> getByClubId(Long clubId) {
        return repository.findByClub_Id(clubId);
    }

    // ----- CREATE --------------------------------------------------------
    public Event create(Event event, Long clubId) {
        if (event.getResourceId() != null) {
            validateResourceAvailable(event.getResourceId());
        }
        if (clubId != null) {
            Club club = clubRepository.findById(clubId).orElse(null);
            event.setClub(club);
        }
        Event saved = repository.save(event);
        if (saved.getStatus() == EventStatus.PUBLISHED) {
            eventProducer.publishEventPublished(saved);
        }
        return saved;
    }

    // ----- UPDATE --------------------------------------------------------
    public Optional<Event> update(Long id, Event updated, Long clubId) {
        return repository.findById(id).map(existing -> {
            if (updated.getResourceId() != null) {
                validateResourceAvailable(updated.getResourceId());
            }
            existing.setOrganizerType(updated.getOrganizerType());
            existing.setOrganizerId(updated.getOrganizerId());
            existing.setTitle(updated.getTitle());
            existing.setDescription(updated.getDescription());
            existing.setDates(updated.getDates());
            existing.setCapacity(updated.getCapacity());
            existing.setRoomId(updated.getRoomId());
            existing.setReservationId(updated.getReservationId());
            existing.setResourceId(updated.getResourceId());
            EventStatus previousStatus = existing.getStatus();
            existing.setStatus(updated.getStatus());
            if (clubId != null) {
                Club club = clubRepository.findById(clubId).orElse(null);
                existing.setClub(club);
            } else {
                existing.setClub(null);
            }
            Event saved = repository.save(existing);
            if (previousStatus != EventStatus.CANCELLED && saved.getStatus() == EventStatus.CANCELLED) {
                eventProducer.publishEventCancelled(saved.getId(), saved.getTitle(), saved.getOrganizerId());
            } else if (previousStatus != EventStatus.PUBLISHED && saved.getStatus() == EventStatus.PUBLISHED) {
                eventProducer.publishEventPublished(saved);
            }
            return saved;
        });
    }

    private void validateResourceAvailable(Long resourceId) {
        ResourceDto resource = fetchResource(resourceId);
        if (!resource.active()) {
            throw new ResourceNotAvailableException(
                    "La ressource " + resourceId + " n'est pas disponible");
        }
    }

    private ResourceDto fetchResource(Long resourceId) {
        try {
            ResourceDto resource = reservationsClient.getResourceById(resourceId);
            if (resource == null || resource.id() == null) {
                throw new RemoteResponseException(
                        "Réponse invalide ou incomplète reçue de ms-reservations");
            }
            return resource;
        } catch (RemoteResourceNotFoundException | RemoteServiceUnavailableException | RemoteResponseException e) {
            throw e;
        } catch (RetryableException e) {
            throw new RemoteServiceUnavailableException(
                    "Service ms-reservations inaccessible", e);
        } catch (DecodeException e) {
            throw new RemoteResponseException(
                    "Réponse de ms-reservations impossible à décoder", e);
        } catch (FeignException.ServiceUnavailable e) {
            throw new RemoteServiceUnavailableException(
                    "Aucune instance ms-reservations disponible", e);
        } catch (FeignException e) {
            if (e.status() == 401 || e.status() == 403) {
                throw e;
            }
            if (e.status() == 404) {
                throw new RemoteResourceNotFoundException(
                        "Ressource " + resourceId + " introuvable dans ms-reservations");
            }
            if (e.status() == -1 || e.status() >= 500) {
                throw new RemoteServiceUnavailableException(
                        "Service ms-reservations indisponible (HTTP " + e.status() + ")", e);
            }
            throw new RemoteResponseException(
                    "Erreur lors de la lecture de la réponse de ms-reservations (HTTP " + e.status() + ")", e);
        }
    }

    // ----- DELETE --------------------------------------------------------
    public void delete(Long id) {
        Optional<Event> existing = repository.findById(id);
        repository.deleteById(id);
        existing.ifPresent(ev ->
                eventProducer.publishEventCancelled(ev.getId(), ev.getTitle(), ev.getOrganizerId()));
    }

    // ----- FALLBACK ------------------------------------------------------
    public List<Event> fallbackGetAllEvents(Throwable t) {
        return List.of();
    }
}
