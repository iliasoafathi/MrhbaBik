package ma.pfa.tourisme.avis.repository;

import java.util.List;
import java.util.Optional;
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
