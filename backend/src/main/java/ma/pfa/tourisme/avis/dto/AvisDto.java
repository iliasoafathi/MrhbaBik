package ma.pfa.tourisme.avis.dto;

import java.time.LocalDateTime;
import ma.pfa.tourisme.avis.entity.Avis;
import ma.pfa.tourisme.avis.entity.Sentiment;
import ma.pfa.tourisme.compte.entity.Voyageur;

/**
 * Avis affiché publiquement (EF-28).
 *
 * @param auteur    prénom et initiale du nom, jamais l'email
 * @param sentiment null tant que l'avis n'est pas analysé (badge « Non analysé »)
 */
public record AvisDto(Long id, String auteur, int note, String texte, LocalDateTime date, Sentiment sentiment) {

    /** Le voyageur de l'avis doit être chargé. */
    public static AvisDto depuis(Avis a) {
        return new AvisDto(a.getId(), auteur(a.getVoyageur()), a.getNote(), a.getTexte(), a.getDate(),
                a.getSentiment());
    }

    private static String auteur(Voyageur v) {
        String nom = v.getNom().strip();
        return nom.isEmpty()
                ? v.getPrenom()
                : v.getPrenom() + " " + nom.substring(0, nom.offsetByCodePoints(0, 1)).toUpperCase() + ".";
    }
}
