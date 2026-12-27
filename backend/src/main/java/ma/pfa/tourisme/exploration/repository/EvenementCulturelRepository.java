package ma.pfa.tourisme.exploration.repository;

import java.time.LocalDate;
import java.util.Optional;
import ma.pfa.tourisme.exploration.entity.EvenementCulturel;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface EvenementCulturelRepository
        extends JpaRepository<EvenementCulturel, Long>, JpaSpecificationExecutor<EvenementCulturel> {

    /** Liste d'administration (EF-31), événements passés compris. */
    @Override
    @EntityGraph(attributePaths = "ville")
    Page<EvenementCulturel> findAll(Specification<EvenementCulturel> spec, Pageable pageable);

    /** Événements en cours ou à venir (fin, ou début si pas de fin, >= aujourd'hui), du plus proche au plus lointain. */
    @EntityGraph(attributePaths = "ville")
    @Query(value = """
            SELECT e FROM EvenementCulturel e
            WHERE COALESCE(e.dateFin, e.dateDebut) >= :aujourdhui
              AND (:villeId IS NULL OR e.ville.id = :villeId)
            ORDER BY e.dateDebut, e.id
            """, countQuery = """
            SELECT COUNT(e) FROM EvenementCulturel e
            WHERE COALESCE(e.dateFin, e.dateDebut) >= :aujourdhui
              AND (:villeId IS NULL OR e.ville.id = :villeId)
            """)
    Page<EvenementCulturel> trouverAVenir(@Param("aujourdhui") LocalDate aujourdhui,
                                          @Param("villeId") Long villeId, Pageable pageable);

    @EntityGraph(attributePaths = "ville")
    Optional<EvenementCulturel> findWithVilleById(Long id);
}
