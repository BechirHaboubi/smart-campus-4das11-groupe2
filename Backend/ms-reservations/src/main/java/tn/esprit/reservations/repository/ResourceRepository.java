package tn.esprit.reservations.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.esprit.reservations.entity.Resource;
import tn.esprit.reservations.entity.ResourceType;

import java.util.List;

public interface ResourceRepository extends JpaRepository<Resource, Long> {
    boolean existsByNameIgnoreCaseAndType(String name, ResourceType type);
    boolean existsByNameIgnoreCaseAndTypeAndIdNot(String name, ResourceType type, Long id);
    List<Resource> findByTypeOrderByName(ResourceType type);
    List<Resource> findByActiveOrderByName(boolean active);
    List<Resource> findByTypeAndActiveOrderByName(ResourceType type, boolean active);
}