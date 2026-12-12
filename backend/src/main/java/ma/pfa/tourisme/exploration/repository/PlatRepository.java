package ma.pfa.tourisme.exploration.repository;

import java.util.Collection;
import java.util.List;
import ma.pfa.tourisme.exploration.entity.Plat;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PlatRepository extends JpaRepository<Plat, Long> {

    List<Plat> findByVilleId(Long villeId);

    /** Plats de plusieurs villes, avec leur ville, triés par ville puis par nom. */
    @EntityGraph(attributePaths = "ville")
    List<Plat> findByVilleIdInOrderByVilleNomAscNomAsc(Collection<Long> villeIds);
}
