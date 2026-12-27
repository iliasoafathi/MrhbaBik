package ma.pfa.tourisme.avis.repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import ma.pfa.tourisme.avis.dto.CompteSentiment;
import ma.pfa.tourisme.avis.dto.LieuAvecAvisDto;
import ma.pfa.tourisme.avis.dto.ResumeAvisDto;
import ma.pfa.tourisme.avis.entity.Avis;
import ma.pfa.tourisme.avis.entity.Sentiment;
import org.springframework.data.domain.Limit;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

public interface AvisRepository extends JpaRepository<Avis, Long> {

    @EntityGraph(attributePaths = "voyageur")
    Page<Avis> findByLieuId(Long lieuId, Pageable pageable);

    @EntityGraph(attributePaths = "voyageur")
    Page<Avis> findByLieuIdAndSentiment(Long lieuId, Sentiment sentiment, Pageable pageable);

    @EntityGraph(attributePaths = "voyageur")
    Optional<Avis> findByVoyageurIdAndLieuId(Long voyageurId, Long lieuId);

    boolean existsByVoyageurIdAndLieuId(Long voyageurId, Long lieuId);

    boolean existsByLieuId(Long lieuId);

    /** Tous les avis de la plateforme (EF-32), auteur et lieu chargés. */
    @EntityGraph(attributePaths = {"voyageur", "lieu", "lieu.ville"})
    Page<Avis> findAvecLieuBy(Pageable pageable);

    @EntityGraph(attributePaths = {"voyageur", "lieu", "lieu.ville"})
    Page<Avis> findAvecLieuBySentiment(Sentiment sentiment, Pageable pageable);

    /** Nombre d'avis par sentiment (null = non analysé) sur [debut, fin[ (EF-33). */
    @Query("""
            select new ma.pfa.tourisme.avis.dto.CompteSentiment(a.sentiment, count(a)) from Avis a
            where (:lieuId is null or a.lieu.id = :lieuId) and a.date >= :debut and a.date < :fin
            group by a.sentiment
            """)
    List<CompteSentiment> compterParSentiment(@Param("lieuId") Long lieuId, @Param("debut") LocalDateTime debut,
                                              @Param("fin") LocalDateTime fin);

    /** Lieux ayant au moins un avis, pour filtrer les statistiques (EF-33). */
    @Query("""
            select new ma.pfa.tourisme.avis.dto.LieuAvecAvisDto(l.id, l.nom, v.nom, count(a))
            from Avis a join a.lieu l join l.ville v
            group by l.id, l.nom, v.nom
            order by l.nom, l.id
            """)
    List<LieuAvecAvisDto> lieuxAvecAvis();

    @EntityGraph(attributePaths = {"voyageur", "lieu"})
    Optional<Avis> findAvecVoyageurEtLieuById(Long id);

    @Query("select new ma.pfa.tourisme.avis.dto.ResumeAvisDto(avg(a.note), count(a)) from Avis a "
            + "where a.lieu.id = :lieuId")
    ResumeAvisDto resumer(@Param("lieuId") Long lieuId);

    /** Renvoie 0 si l'avis a été supprimé entre-temps. */
    @Transactional
    @Modifying
    @Query("update Avis a set a.note = :note, a.texte = :texte, a.sentiment = :sentiment, a.scoreSentiment = :score "
            + "where a.id = :id")
    int modifier(@Param("id") Long id, @Param("note") int note, @Param("texte") String texte,
                 @Param("sentiment") Sentiment sentiment, @Param("score") Double score);

    /** Avis non analysés après un identifiant donné : la réanalyse avance ainsi de lot en lot. */
    List<Avis> findBySentimentIsNullAndIdGreaterThanOrderByIdAsc(Long id, Limit limite);

    /** Sans effet (0) si l'avis a été modifié, analysé ou supprimé pendant l'appel à l'IA. */
    @Transactional
    @Modifying
    @Query("update Avis a set a.sentiment = :sentiment, a.scoreSentiment = :score "
            + "where a.id = :id and a.sentiment is null and a.texte = :texte")
    int enregistrerSentiment(@Param("id") Long id, @Param("texte") String texte,
                             @Param("sentiment") Sentiment sentiment, @Param("score") Double score);
}
