package ma.pfa.tourisme.exploration.repository;

import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import ma.pfa.tourisme.exploration.entity.Favori;
import org.springframework.data.jpa.repository.JpaRepository;

public interface FavoriRepository extends JpaRepository<Favori, Long> {

    Page<Favori> findByVoyageurId(Long voyageurId, Pageable pageable);

    Optional<Favori> findByVoyageurIdAndLieuId(Long voyageurId, Long lieuId);

    boolean existsByVoyageurIdAndLieuId(Long voyageurId, Long lieuId);
}
