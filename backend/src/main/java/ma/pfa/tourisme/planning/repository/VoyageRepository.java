package ma.pfa.tourisme.planning.repository;

import java.util.Optional;
import ma.pfa.tourisme.planning.entity.Voyage;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface VoyageRepository extends JpaRepository<Voyage, Long> {

    Page<Voyage> findByVoyageurId(Long voyageurId, Pageable pageable);

    Optional<Voyage> findByLienPartageAndEstPartageTrue(String lienPartage);
}
