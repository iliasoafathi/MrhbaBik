package ma.pfa.tourisme.reconnaissance.repository;

import ma.pfa.tourisme.reconnaissance.entity.ReconnaissanceMonument;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ReconnaissanceMonumentRepository extends JpaRepository<ReconnaissanceMonument, Long> {

    Page<ReconnaissanceMonument> findByVoyageurId(Long voyageurId, Pageable pageable);
}
