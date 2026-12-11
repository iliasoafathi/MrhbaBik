package ma.pfa.tourisme.avis.repository;

import ma.pfa.tourisme.avis.entity.Avis;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AvisRepository extends JpaRepository<Avis, Long> {

    Page<Avis> findByLieuId(Long lieuId, Pageable pageable);

    Page<Avis> findByVoyageurId(Long voyageurId, Pageable pageable);
}
