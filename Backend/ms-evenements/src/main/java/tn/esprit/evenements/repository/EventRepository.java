package tn.esprit.evenements.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.esprit.evenements.entity.Event;

import java.util.List;

public interface EventRepository extends JpaRepository<Event, Long> {
    List<Event> findByClub_Id(Long clubId);
}
