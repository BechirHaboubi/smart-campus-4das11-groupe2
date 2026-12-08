package tn.esprit.evenements.service;

import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import org.springframework.stereotype.Service;
import tn.esprit.evenements.entity.Event;
import tn.esprit.evenements.entity.Registration;
import tn.esprit.evenements.entity.enums.RegistrationStatus;
import tn.esprit.evenements.repository.EventRepository;
import tn.esprit.evenements.repository.RegistrationRepository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Service
public class RegistrationService {

    private final RegistrationRepository repository;
    private final EventRepository eventRepository;

    public RegistrationService(RegistrationRepository repository, EventRepository eventRepository) {
        this.repository = repository;
        this.eventRepository = eventRepository;
    }

    // ----- READ ----------------------------------------------------------
    @CircuitBreaker(name = "eventCB", fallbackMethod = "fallbackGetAllRegistrations")
    public List<Registration> getAll() {
        return repository.findAll();
    }

    public Optional<Registration> getById(Long id) {
        return repository.findById(id);
    }

    public List<Registration> getByEventId(Long eventId) {
        return repository.findByEvent_Id(eventId);
    }

    public List<Registration> getByUserId(String userId) {
        return repository.findByUserId(userId);
    }

    // ----- CREATE (register for event) -----------------------------------
    public Registration create(Registration registration, Long eventId) {
        Event event = eventRepository.findById(eventId)
                .orElseThrow(() -> new RuntimeException("Event not found with id: " + eventId));
        registration.setEvent(event);
        registration.setRegisteredAt(LocalDateTime.now());

        // Check capacity: if the event has capacity and confirmed count >= capacity, waitlist
        long confirmedCount = repository.findByEvent_Id(eventId).stream()
                .filter(r -> r.getStatus() == RegistrationStatus.CONFIRMED)
                .count();

        if (event.getCapacity() != null && confirmedCount >= event.getCapacity()) {
            registration.setStatus(RegistrationStatus.WAITLISTED);
            int waitlistSize = (int) repository.findByEvent_Id(eventId).stream()
                    .filter(r -> r.getStatus() == RegistrationStatus.WAITLISTED)
                    .count();
            registration.setWaitlistRank(waitlistSize + 1);
        } else {
            registration.setStatus(RegistrationStatus.CONFIRMED);
        }

        return repository.save(registration);
    }

    // ----- UPDATE --------------------------------------------------------
    public Optional<Registration> update(Long id, Registration updated, Long eventId) {
        return repository.findById(id).map(existing -> {
            existing.setUserId(updated.getUserId());
            existing.setStatus(updated.getStatus());
            existing.setWaitlistRank(updated.getWaitlistRank());
            if (eventId != null) {
                Event event = eventRepository.findById(eventId).orElse(null);
                existing.setEvent(event);
            }
            return repository.save(existing);
        });
    }

    // ----- DELETE --------------------------------------------------------
    public void delete(Long id) {
        repository.deleteById(id);
    }

    // ----- FALLBACK ------------------------------------------------------
    public List<Registration> fallbackGetAllRegistrations(Throwable t) {
        return List.of();
    }
}
