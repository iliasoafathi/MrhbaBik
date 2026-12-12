package ma.pfa.tourisme.exploration.repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import ma.pfa.tourisme.exploration.entity.Ville;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface VilleRepository extends JpaRepository<Ville, Long> {

    Optional<Ville> findByNomIgnoreCase(String nom);

    List<Ville> findByRegionIn(Collection<String> regions);

    List<Ville> findAllByOrderByNomAsc();

    /** Ville la plus proche d'un point (index GiST, opérateur KNN de PostGIS). */
    @Query(value = """
            SELECT * FROM ville
            ORDER BY geom <-> ST_SetSRID(ST_MakePoint(:longitude, :latitude), 4326)
            LIMIT 1
            """, nativeQuery = true)
    Optional<Ville> trouverLaPlusProche(@Param("latitude") double latitude, @Param("longitude") double longitude);
}
