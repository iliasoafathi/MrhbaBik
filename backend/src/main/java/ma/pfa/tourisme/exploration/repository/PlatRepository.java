package ma.pfa.tourisme.exploration.repository;

import java.util.Collection;
import java.util.List;
import ma.pfa.tourisme.exploration.entity.Plat;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface PlatRepository extends JpaRepository<Plat, Long>, JpaSpecificationExecutor<Plat> {

    /** Liste d'administration (EF-31), ville chargée. */
    @Override
    @EntityGraph(attributePaths = "ville")
    Page<Plat> findAll(Specification<Plat> spec, Pageable pageable);

    List<Plat> findByVilleId(Long villeId);

    /** Plats de plusieurs villes, avec leur ville, triés par ville puis par nom. */
    @EntityGraph(attributePaths = "ville")
    List<Plat> findByVilleIdInOrderByVilleNomAscNomAsc(Collection<Long> villeIds);
}
