package ma.pfa.tourisme.exploration.repository;

import java.util.List;
import ma.pfa.tourisme.exploration.entity.NumeroUrgence;
import org.springframework.data.jpa.repository.JpaRepository;

public interface NumeroUrgenceRepository extends JpaRepository<NumeroUrgence, Long> {

    /** Numéros nationaux (ville null) et numéros propres à la ville. */
    List<NumeroUrgence> findByVilleIsNullOrVilleId(Long villeId);
}
