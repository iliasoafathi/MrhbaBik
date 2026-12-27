package ma.pfa.tourisme.exploration.repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import ma.pfa.tourisme.exploration.entity.Monument;
import org.springframework.data.domain.Limit;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface MonumentRepository extends JpaRepository<Monument, Long>, JpaSpecificationExecutor<Monument> {

    /** Liste d'administration (EF-31), ville chargée. */
    @Override
    @EntityGraph(attributePaths = "ville")
    Page<Monument> findAll(Specification<Monument> spec, Pageable pageable);

    Optional<Monument> findByCodeApiVision(String codeApiVision);

    /** Quelques monuments d'une ville (suggestions du tableau de bord). */
    List<Monument> findByVilleIdOrderByNomAsc(Long villeId, Limit limite);

    /** Monuments d'une ville, ville chargée (reconnaissance et recherche manuelle). */
    @EntityGraph(attributePaths = "ville")
    List<Monument> findAvecVilleByVilleIdOrderByNomAsc(Long villeId, Limit limite);

    @EntityGraph(attributePaths = "ville")
    List<Monument> findAvecVilleByIdIn(Collection<Long> ids);

    @EntityGraph(attributePaths = "ville")
    Optional<Monument> findAvecVilleById(Long id);
}
