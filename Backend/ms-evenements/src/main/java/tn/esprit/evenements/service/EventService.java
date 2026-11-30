package tn.esprit.evenements.service;

import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import org.springframework.stereotype.Service;
import tn.esprit.evenements.entity.Club;
import tn.esprit.evenements.entity.Event;
import tn.esprit.evenements.repository.ClubRepository;
import tn.esprit.evenements.repository.EventRepository;

import java.util.List;
import java.util.Optional;

@Service
public class EventService {

    private final EventRepository repository;
    private final ClubRepository clubRepository;

    public EventService(EventRepository repository, ClubRepository clubRepository) {
        this.repository = repository;
        this.clubRepository = clubRepository;
    }

    // ----- READ (list) ----------------------------------------------------
    @CircuitBreaker(name = "eventCB", fallbackMethod = "fallbackGetAllEvents")
    public List<Event> getAll() {
        return repository.findAll();
    }

    public Optional<Event> getById(Long id) {
        return repository.findById(id);
    }

    public List<Event> getByClubId(Long clubId) {
        return repository.findByClub_Id(clubId);
    }

    // ----- CREATE --------------------------------------------------------
    public Event create(Event event, Long clubId) {
        if (clubId != null) {
            Club club = clubRepository.findById(clubId).orElse(null);
            event.setClub(club);
        }
        return repository.save(event);
    }

    // ----- UPDATE --------------------------------------------------------
    public Optional<Event> update(Long id, Event updated, Long clubId) {
        return repository.findById(id).map(existing -> {
            existing.setOrganizerType(updated.getOrganizerType());
            existing.setOrganizerId(updated.getOrganizerId());
            existing.setTitle(updated.getTitle());
            existing.setDescription(updated.getDescription());
            existing.setDates(updated.getDates());
            existing.setCapacity(updated.getCapacity());
            existing.setRoomId(updated.getRoomId());
            existing.setReservationId(updated.getReservationId());
            existing.setStatus(updated.getStatus());
            if (clubId != null) {
                Club club = clubRepository.findById(clubId).orElse(null);
                existing.setClub(club);
            } else {
                existing.setClub(null);
            }
            return repository.save(existing);
        });
    }

    // ----- DELETE --------------------------------------------------------
    public void delete(Long id) {
        repository.deleteById(id);
    }

    // ----- FALLBACK ------------------------------------------------------
    public List<Event> fallbackGetAllEvents(Throwable t) {
        return List.of();
    }
}
