package tn.esprit.annonces.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.esprit.annonces.entity.Annonce;

public interface AnnonceRepository extends JpaRepository<Annonce, Long> {
    // Spring Data JPA provides CRUD methods automatically.
}
