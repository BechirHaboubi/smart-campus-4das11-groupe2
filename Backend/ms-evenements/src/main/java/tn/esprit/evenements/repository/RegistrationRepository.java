package tn.esprit.evenements.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.esprit.evenements.entity.Registration;

import java.util.List;

public interface RegistrationRepository extends JpaRepository<Registration, Long> {
    List<Registration> findByEvent_Id(Long eventId);
    List<Registration> findByUserId(String userId);
}
