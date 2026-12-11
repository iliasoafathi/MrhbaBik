package ma.pfa.tourisme.exploration.repository;

import java.util.List;
import ma.pfa.tourisme.exploration.entity.Plat;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PlatRepository extends JpaRepository<Plat, Long> {

    List<Plat> findByVilleId(Long villeId);
}
