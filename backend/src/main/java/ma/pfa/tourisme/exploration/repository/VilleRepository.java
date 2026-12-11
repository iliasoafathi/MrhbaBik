package ma.pfa.tourisme.exploration.repository;

import java.util.Optional;
import ma.pfa.tourisme.exploration.entity.Ville;
import org.springframework.data.jpa.repository.JpaRepository;

public interface VilleRepository extends JpaRepository<Ville, Long> {

    Optional<Ville> findByNomIgnoreCase(String nom);
}
