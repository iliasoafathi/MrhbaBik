package ma.pfa.tourisme.exploration.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import ma.pfa.tourisme.exploration.entity.Activite;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ActiviteRepository extends JpaRepository<Activite, Long> {

    Page<Activite> findByVilleId(Long villeId, Pageable pageable);
}
