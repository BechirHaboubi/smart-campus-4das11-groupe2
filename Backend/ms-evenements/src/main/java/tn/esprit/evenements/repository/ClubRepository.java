package tn.esprit.evenements.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.esprit.evenements.entity.Club;

public interface ClubRepository extends JpaRepository<Club, Long> {
}
