package ma.pfa.tourisme.exploration.repository;

import java.util.List;
import ma.pfa.tourisme.exploration.entity.ServiceVoyageur;
import ma.pfa.tourisme.exploration.entity.TypeService;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ServiceVoyageurRepository extends JpaRepository<ServiceVoyageur, Long> {

    @EntityGraph(attributePaths = "partenaire")
    List<ServiceVoyageur> findByType(TypeService type, Sort tri);

    @EntityGraph(attributePaths = "partenaire")
    List<ServiceVoyageur> findAllBy(Sort tri);
}
