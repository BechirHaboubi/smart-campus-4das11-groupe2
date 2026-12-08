package tn.esprit.evenements.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.esprit.evenements.entity.Membership;

import java.util.List;

public interface MembershipRepository extends JpaRepository<Membership, Long> {
    List<Membership> findByClub_Id(Long clubId);
    List<Membership> findByUserId(String userId);
}
