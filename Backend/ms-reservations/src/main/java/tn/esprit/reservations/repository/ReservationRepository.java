package tn.esprit.reservations.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import tn.esprit.reservations.entity.Reservation;
import tn.esprit.reservations.entity.ReservationStatus;
import tn.esprit.reservations.entity.SourceType;

import java.time.LocalDateTime;
import java.util.List;

public interface ReservationRepository extends JpaRepository<Reservation, Long> {

    @Query("SELECT r FROM Reservation r WHERE r.resource.id = :resourceId " +
           "AND r.status IN (:statuses) " +
           "AND r.startDateTime < :end AND r.endDateTime > :start")
    List<Reservation> findOverlapping(
            @Param("resourceId") Long resourceId,
            @Param("statuses") List<ReservationStatus> statuses,
            @Param("start") LocalDateTime start,
            @Param("end") LocalDateTime end);

    @Query("SELECT r FROM Reservation r WHERE r.resource.id = :resourceId " +
           "AND r.status IN (:statuses) " +
           "AND r.startDateTime < :end AND r.endDateTime > :start " +
           "AND r.id <> :excludeId")
    List<Reservation> findOverlappingExcluding(
            @Param("resourceId") Long resourceId,
            @Param("statuses") List<ReservationStatus> statuses,
            @Param("start") LocalDateTime start,
            @Param("end") LocalDateTime end,
            @Param("excludeId") Long excludeId);

    List<Reservation> findBySourceTypeAndSourceReference(SourceType sourceType, String sourceReference);
}
