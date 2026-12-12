package ma.pfa.tourisme.exploration.repository;

import java.util.List;
import java.util.Optional;
import ma.pfa.tourisme.exploration.entity.Monument;
import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MonumentRepository extends JpaRepository<Monument, Long> {

    Optional<Monument> findByCodeApiVision(String codeApiVision);

    /** Quelques monuments d'une ville (suggestions du tableau de bord). */
    List<Monument> findByVilleIdOrderByNomAsc(Long villeId, Limit limite);
}
