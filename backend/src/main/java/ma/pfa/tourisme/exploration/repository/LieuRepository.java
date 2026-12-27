package ma.pfa.tourisme.exploration.repository;

import ma.pfa.tourisme.exploration.entity.CategorieLieu;
import java.util.List;
import org.springframework.data.domain.Limit;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import ma.pfa.tourisme.exploration.entity.Lieu;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface LieuRepository extends JpaRepository<Lieu, Long>, JpaSpecificationExecutor<Lieu> {

    /** Liste d'administration (EF-31), ville chargée. */
    @Override
    @EntityGraph(attributePaths = "ville")
    Page<Lieu> findAll(Specification<Lieu> spec, Pageable pageable);

    Page<Lieu> findByVilleIdAndCategorie(Long villeId, CategorieLieu categorie, Pageable pageable);

    /** Quelques lieux d'une catégorie dans une ville (suggestions du tableau de bord). */
    /** Tous les lieux d'une ville, monuments compris (héritage JOINED), dans un ordre stable. */
    List<Lieu> findByVilleIdOrderByIdAsc(Long villeId);

    List<Lieu> findByVilleIdAndCategorieOrderByNomAsc(Long villeId, CategorieLieu categorie, Limit limite);

    /** Ligne renvoyée par la recherche de proximité (projection native). */
    interface LieuProche {
        Long getId();
        String getNom();
        String getCategorie();
        boolean getMonument();
        String getAdresse();
        double getLatitude();
        double getLongitude();
        String getHoraires();
        double getDistance();
    }

    /**
     * Lieux dans un rayon (mètres) autour d'un point, du plus proche au plus éloigné (EF-20, EF-21).
     * ST_DWithin sur geom::geography utilise l'index idx_lieu_geog (V10).
     * categorie NULL = toutes ; monuments = true pour ne garder que les monuments (jointure sur monument).
     */
    @Query(value = """
            SELECT l.id, l.nom, l.categorie, (m.id IS NOT NULL) AS monument, l.adresse, l.latitude, l.longitude,
                   l.horaires,
                   ST_Distance(l.geom::geography, ST_SetSRID(ST_MakePoint(:longitude, :latitude), 4326)::geography)
                       AS distance
            FROM lieu l LEFT JOIN monument m ON m.id = l.id
            WHERE ST_DWithin(l.geom::geography, ST_SetSRID(ST_MakePoint(:longitude, :latitude), 4326)::geography,
                             :rayon)
              AND (CAST(:categorie AS varchar) IS NULL OR l.categorie = CAST(:categorie AS varchar))
              AND (:monuments = false OR m.id IS NOT NULL)
            ORDER BY distance, l.id
            """,
            countQuery = """
            SELECT count(*)
            FROM lieu l LEFT JOIN monument m ON m.id = l.id
            WHERE ST_DWithin(l.geom::geography, ST_SetSRID(ST_MakePoint(:longitude, :latitude), 4326)::geography,
                             :rayon)
              AND (CAST(:categorie AS varchar) IS NULL OR l.categorie = CAST(:categorie AS varchar))
              AND (:monuments = false OR m.id IS NOT NULL)
            """,
            nativeQuery = true)
    Page<LieuProche> trouverAProximite(@Param("latitude") double latitude, @Param("longitude") double longitude,
                                       @Param("rayon") double rayon, @Param("categorie") String categorie,
                                       @Param("monuments") boolean monuments, Pageable pageable);
}
