package ma.pfa.tourisme.planning.repository;

import java.util.Optional;
import ma.pfa.tourisme.planning.entity.Voyage;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface VoyageRepository extends JpaRepository<Voyage, Long> {

    @EntityGraph(attributePaths = "destinationPrincipale")
    Page<Voyage> findByVoyageurId(Long voyageurId, Pageable pageable);

    /** Filtre sur le propriétaire : un voyageur n'atteint jamais le voyage d'un autre. */
    Optional<Voyage> findByIdAndVoyageurId(Long id, Long voyageurId);

    Optional<Voyage> findByLienPartageAndEstPartageTrue(String lienPartage);
}
