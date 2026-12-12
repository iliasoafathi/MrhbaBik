package ma.pfa.tourisme.exploration.repository;

import java.util.Optional;
import ma.pfa.tourisme.exploration.entity.Activite;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface ActiviteRepository extends JpaRepository<Activite, Long>, JpaSpecificationExecutor<Activite> {

    Page<Activite> findByVilleId(Long villeId, Pageable pageable);

    /** Catalogue filtré (EF-22) : ville et partenaire chargés avec l'activité (pas de N+1). */
    @Override
    @EntityGraph(attributePaths = {"ville", "partenaire"})
    Page<Activite> findAll(Specification<Activite> spec, Pageable pageable);

    @EntityGraph(attributePaths = {"ville", "partenaire"})
    Optional<Activite> findWithVilleAndPartenaireById(Long id);
}
