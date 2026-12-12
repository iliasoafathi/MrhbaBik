package ma.pfa.tourisme.compte.repository;

import java.util.Optional;
import ma.pfa.tourisme.compte.entity.Voyageur;
import org.springframework.data.jpa.repository.JpaRepository;

public interface VoyageurRepository extends JpaRepository<Voyageur, Long> {

    Optional<Voyageur> findByEmail(String email);
}
