package ma.pfa.tourisme.exploration.repository;

import java.util.List;
import ma.pfa.tourisme.exploration.entity.TypeService;
import ma.pfa.tourisme.exploration.entity.ServiceVoyageur;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ServiceVoyageurRepository extends JpaRepository<ServiceVoyageur, Long> {

    List<ServiceVoyageur> findByType(TypeService type);
}
