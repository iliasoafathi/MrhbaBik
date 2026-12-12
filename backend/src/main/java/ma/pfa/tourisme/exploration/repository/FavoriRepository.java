package ma.pfa.tourisme.exploration.repository;

import java.util.List;
import java.util.Optional;
import ma.pfa.tourisme.exploration.entity.Favori;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import java.time.LocalDateTime;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface FavoriRepository extends JpaRepository<Favori, Long> {

    Page<Favori> findByVoyageurId(Long voyageurId, Pageable pageable);

    /** Favoris d'un voyageur, du plus récent au plus ancien, lieu chargé (EF-24). */
    @EntityGraph(attributePaths = {"lieu", "lieu.ville"})
    List<Favori> findByVoyageurIdOrderByDateAjoutDesc(Long voyageurId);

    Optional<Favori> findByVoyageurIdAndLieuId(Long voyageurId, Long lieuId);

    boolean existsByVoyageurIdAndLieuId(Long voyageurId, Long lieuId);

    /** Ajout idempotent, sûr en cas de requêtes simultanées (double clic, deux onglets) : aucun doublon. */
    @Modifying
    @Query(value = """
            INSERT INTO favori (date_ajout, voyageur_id, lieu_id) VALUES (:dateAjout, :voyageurId, :lieuId)
            ON CONFLICT (voyageur_id, lieu_id) DO NOTHING
            """, nativeQuery = true)
    int ajouterSiAbsent(@Param("voyageurId") Long voyageurId, @Param("lieuId") Long lieuId,
                        @Param("dateAjout") LocalDateTime dateAjout);
}
