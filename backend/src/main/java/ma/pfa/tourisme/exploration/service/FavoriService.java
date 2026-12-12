package ma.pfa.tourisme.exploration.service;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import lombok.RequiredArgsConstructor;
import ma.pfa.tourisme.commun.erreur.RessourceIntrouvableException;
import ma.pfa.tourisme.compte.entity.Voyageur;
import ma.pfa.tourisme.compte.repository.VoyageurRepository;
import ma.pfa.tourisme.exploration.dto.FavoriDto;
import ma.pfa.tourisme.exploration.entity.Favori;
import ma.pfa.tourisme.exploration.entity.Lieu;
import ma.pfa.tourisme.exploration.entity.Monument;
import ma.pfa.tourisme.exploration.repository.FavoriRepository;
import ma.pfa.tourisme.exploration.repository.LieuRepository;
import org.hibernate.Hibernate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Favoris du voyageur connecté (EF-24) : ajout idempotent, retrait, liste pour la carte. */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class FavoriService {

    private final FavoriRepository favoriRepository;
    private final LieuRepository lieuRepository;
    private final VoyageurRepository voyageurRepository;
    private final Clock horloge;

    public List<FavoriDto> mesFavoris(String email) {
        LocalDateTime maintenant = LocalDateTime.now(horloge);
        return favoriRepository.findByVoyageurIdOrderByDateAjoutDesc(voyageur(email).getId()).stream()
                .map(f -> versDto(f, maintenant))
                .toList();
    }

    /** Ajouter un lieu déjà favori ne crée pas de doublon : le favori existant est renvoyé. */
    @Transactional
    public FavoriDto ajouter(String email, Long lieuId) {
        Long voyageurId = voyageur(email).getId();
        if (!lieuRepository.existsById(lieuId)) {
            throw new RessourceIntrouvableException("Lieu introuvable.");
        }
        favoriRepository.ajouterSiAbsent(voyageurId, lieuId, LocalDateTime.now(horloge));
        Favori favori = favoriRepository.findByVoyageurIdAndLieuId(voyageurId, lieuId)
                .orElseThrow(() -> new RessourceIntrouvableException("Lieu introuvable."));
        return versDto(favori, LocalDateTime.now(horloge));
    }

    /** Retirer un lieu qui n'est pas (ou plus) en favori est sans effet. */
    @Transactional
    public void retirer(String email, Long lieuId) {
        favoriRepository.findByVoyageurIdAndLieuId(voyageur(email).getId(), lieuId)
                .ifPresent(favoriRepository::delete);
    }

    private Voyageur voyageur(String email) {
        return voyageurRepository.findByEmail(email)
                .orElseThrow(() -> new RessourceIntrouvableException("Compte voyageur introuvable."));
    }

    private static FavoriDto versDto(Favori f, LocalDateTime maintenant) {
        // Lieu éventuellement chargé en proxy : à déballer pour reconnaître un Monument.
        Lieu l = (Lieu) Hibernate.unproxy(f.getLieu());
        return new FavoriDto(l.getId(), l.getNom(), l.getCategorie(), l instanceof Monument, l.getAdresse(),
                l.getLatitude(), l.getLongitude(), l.getHoraires(), Horaires.statut(l.getHoraires(), maintenant),
                l.getVille().getNom(), f.getDateAjout());
    }
}
