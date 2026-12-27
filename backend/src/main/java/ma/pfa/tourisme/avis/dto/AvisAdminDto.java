package ma.pfa.tourisme.avis.dto;

import java.time.LocalDateTime;
import ma.pfa.tourisme.avis.entity.Avis;
import ma.pfa.tourisme.avis.entity.Sentiment;
import ma.pfa.tourisme.exploration.entity.Lieu;
import ma.pfa.tourisme.exploration.entity.Monument;

/** Avis consulté par l'administrateur (EF-32), avec le lieu concerné. */
public record AvisAdminDto(Long id, String auteur, int note, String texte, LocalDateTime date, Sentiment sentiment,
                           Double scoreSentiment, Long lieuId, String lieu, boolean monument, String ville) {

    public static AvisAdminDto depuis(Avis a) {
        Lieu l = a.getLieu();
        return new AvisAdminDto(a.getId(), AvisDto.depuis(a).auteur(), a.getNote(), a.getTexte(), a.getDate(),
                a.getSentiment(), a.getScoreSentiment(), l.getId(), l.getNom(), l instanceof Monument,
                l.getVille().getNom());
    }
}
