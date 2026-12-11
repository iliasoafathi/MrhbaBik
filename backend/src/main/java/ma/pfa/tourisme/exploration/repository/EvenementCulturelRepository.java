package ma.pfa.tourisme.exploration.repository;

import java.util.List;
import ma.pfa.tourisme.exploration.entity.EvenementCulturel;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EvenementCulturelRepository extends JpaRepository<EvenementCulturel, Long> {

    List<EvenementCulturel> findByVilleId(Long villeId);
}
