package tn.esprit.reservations.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.esprit.reservations.dto.ReservationRequest;
import tn.esprit.reservations.dto.ReservationResponse;
import tn.esprit.reservations.entity.*;
import tn.esprit.reservations.exception.BadRequestException;
import tn.esprit.reservations.exception.ConflictException;
import tn.esprit.reservations.exception.NotFoundException;
import tn.esprit.reservations.producer.ReservationEventProducer;
import tn.esprit.reservations.repository.ReservationRepository;
import tn.esprit.reservations.repository.ResourceRepository;

import java.time.LocalDateTime;
import java.util.List;

@Service
@Transactional(readOnly = true)
public class ReservationService {

    private static final List<ReservationStatus> ACTIVE_STATUSES =
            List.of(ReservationStatus.PENDING, ReservationStatus.APPROVED);

    private final ReservationRepository reservationRepo;
    private final ResourceRepository resourceRepo;
    private final ReservationEventProducer eventProducer;

    public ReservationService(ReservationRepository reservationRepo,
                              ResourceRepository resourceRepo,
                              ReservationEventProducer eventProducer) {
        this.reservationRepo = reservationRepo;
        this.resourceRepo = resourceRepo;
        this.eventProducer = eventProducer;
    }

    @Transactional
    public ReservationResponse create(ReservationRequest req) {
        if (!req.endDateTime().isAfter(req.startDateTime())) {
            throw new BadRequestException("La date de fin doit être postérieure à la date de début");
        }
        Resource resource = resourceRepo.findById(req.resourceId())
                .orElseThrow(() -> new NotFoundException("Ressource " + req.resourceId() + " introuvable"));
        if (!resource.isActive()) {
            throw new BadRequestException("Ressource inactive");
        }
        validateSourceType(req);
        Reservation reservation = new Reservation();
        reservation.setRequesterId(req.requesterId());
        reservation.setResource(resource);
        reservation.setQuantity(req.quantity());
        reservation.setParticipantCount(req.participantCount());
        reservation.setStartDateTime(req.startDateTime());
        reservation.setEndDateTime(req.endDateTime());
        reservation.setStatus(ReservationStatus.PENDING);
        reservation.setSourceType(req.sourceType());
        reservation.setSourceReference(req.sourceReference());
        if (resource.getType() == ResourceType.ROOM) {
            validateRoom(req, resource, null);
        } else {
            validateEquipment(req, resource, null);
        }
        return ReservationResponse.from(reservationRepo.save(reservation));
    }

    public List<ReservationResponse> findAll() {
        return reservationRepo.findAll().stream().map(ReservationResponse::from).toList();
    }

    public ReservationResponse findById(Long id) {
        return ReservationResponse.from(find(id));
    }

    @Transactional
    public ReservationResponse approve(Long id) {
        Reservation reservation = find(id);
        if (reservation.getStatus() != ReservationStatus.PENDING) {
            throw new ConflictException("Seule une réservation PENDING peut être approuvée");
        }
        Resource resource = reservation.getResource();
        if (resource.getType() == ResourceType.ROOM) {
            checkRoomAvailabilityExcluding(reservation, resource);
        } else {
            checkEquipmentAvailabilityExcluding(reservation, resource);
        }
        reservation.setStatus(ReservationStatus.APPROVED);
        eventProducer.publishApproved(reservation);
        return ReservationResponse.from(reservation);
    }

    @Transactional
    public ReservationResponse reject(Long id) {
        Reservation reservation = find(id);
        if (reservation.getStatus() != ReservationStatus.PENDING) {
            throw new ConflictException("Seule une réservation PENDING peut être refusée");
        }
        reservation.setStatus(ReservationStatus.REJECTED);
        eventProducer.publishRejected(reservation);
        return ReservationResponse.from(reservation);
    }

    @Transactional
    public void cancel(Long id) {
        Reservation reservation = find(id);
        if (reservation.getStatus() == ReservationStatus.REJECTED
                || reservation.getStatus() == ReservationStatus.CANCELLED) {
            throw new ConflictException("Cette réservation ne peut pas être annulée");
        }
        reservation.setStatus(ReservationStatus.CANCELLED);
    }

    public List<ReservationResponse> findBySourceReference(String sourceReference) {
        return reservationRepo
                .findBySourceTypeAndSourceReference(SourceType.EVENT, sourceReference)
                .stream().map(ReservationResponse::from).toList();
    }

    private Reservation find(Long id) {
        return reservationRepo.findById(id)
                .orElseThrow(() -> new NotFoundException("Réservation " + id + " introuvable"));
    }

    private void validateSourceType(ReservationRequest req) {
        if (req.sourceType() == SourceType.EVENT && (req.sourceReference() == null || req.sourceReference().isBlank())) {
            throw new BadRequestException("sourceReference est obligatoire pour une réservation EVENT");
        }
        if (req.sourceType() == SourceType.MANUAL && req.sourceReference() != null) {
            throw new BadRequestException("sourceReference doit être absent pour une réservation MANUAL");
        }
    }

    private void validateRoom(ReservationRequest req, Resource resource, Long excludeId) {
        if (req.quantity() != 1) {
            throw new BadRequestException("Une salle doit être réservée avec une quantité égale à 1");
        }
        if (req.participantCount() == null) {
            throw new BadRequestException("Le nombre de participants est obligatoire pour une salle");
        }
        if (resource.getCapacity() == null || req.participantCount() > resource.getCapacity()) {
            throw new BadRequestException("La capacité de la salle est insuffisante");
        }
        List<Reservation> overlapping = excludeId == null
                ? reservationRepo.findOverlapping(resource.getId(), ACTIVE_STATUSES, req.startDateTime(), req.endDateTime())
                : reservationRepo.findOverlappingExcluding(resource.getId(), ACTIVE_STATUSES, req.startDateTime(), req.endDateTime(), excludeId);
        if (!overlapping.isEmpty()) {
            throw new ConflictException("La salle est déjà réservée sur ce créneau");
        }
    }

    private void validateEquipment(ReservationRequest req, Resource resource, Long excludeId) {
        if (req.participantCount() != null) {
            throw new BadRequestException("Le nombre de participants ne doit pas être fourni pour un équipement");
        }
        if (resource.getTotalQuantity() == null || req.quantity() > resource.getTotalQuantity()) {
            throw new BadRequestException("La quantité demandée est supérieure à la quantité disponible");
        }
        List<Reservation> overlapping = excludeId == null
                ? reservationRepo.findOverlapping(resource.getId(), ACTIVE_STATUSES, req.startDateTime(), req.endDateTime())
                : reservationRepo.findOverlappingExcluding(resource.getId(), ACTIVE_STATUSES, req.startDateTime(), req.endDateTime(), excludeId);
        int reserved = overlapping.stream().mapToInt(Reservation::getQuantity).sum();
        int available = resource.getTotalQuantity() - reserved;
        if (req.quantity() > available) {
            throw new ConflictException("La quantité demandée est supérieure à la quantité disponible");
        }
    }

    private void checkRoomAvailabilityExcluding(Reservation reservation, Resource resource) {
        List<Reservation> overlapping = reservationRepo.findOverlappingExcluding(
                resource.getId(), ACTIVE_STATUSES,
                reservation.getStartDateTime(), reservation.getEndDateTime(),
                reservation.getId());
        if (!overlapping.isEmpty()) {
            throw new ConflictException("La salle est déjà réservée sur ce créneau");
        }
    }

    private void checkEquipmentAvailabilityExcluding(Reservation reservation, Resource resource) {
        List<Reservation> overlapping = reservationRepo.findOverlappingExcluding(
                resource.getId(), ACTIVE_STATUSES,
                reservation.getStartDateTime(), reservation.getEndDateTime(),
                reservation.getId());
        int reserved = overlapping.stream().mapToInt(Reservation::getQuantity).sum();
        int available = resource.getTotalQuantity() - reserved;
        if (reservation.getQuantity() > available) {
            throw new ConflictException("La quantité demandée est supérieure à la quantité disponible");
        }
    }
}
