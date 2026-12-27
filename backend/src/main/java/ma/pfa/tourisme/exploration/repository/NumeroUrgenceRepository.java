package ma.pfa.tourisme.exploration.repository;

import java.util.List;
import ma.pfa.tourisme.exploration.entity.NumeroUrgence;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface NumeroUrgenceRepository
        extends JpaRepository<NumeroUrgence, Long>, JpaSpecificationExecutor<NumeroUrgence> {

    /** Liste d'administration (EF-31), ville chargée. */
    @Override
    @EntityGraph(attributePaths = "ville")
    Page<NumeroUrgence> findAll(Specification<NumeroUrgence> spec, Pageable pageable);

    /** Numéros nationaux (ville null) et numéros propres à la ville. */
    @EntityGraph(attributePaths = "ville")
    List<NumeroUrgence> findByVilleIsNullOrVilleIdOrderByIdAsc(Long villeId);

    /** Numéros nationaux uniquement. */
    List<NumeroUrgence> findByVilleIsNullOrderByIdAsc();
}
