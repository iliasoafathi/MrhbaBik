package ma.pfa.tourisme.exploration.service;

import java.time.Clock;
import java.time.LocalDateTime;
import lombok.RequiredArgsConstructor;
import ma.pfa.tourisme.commun.erreur.RequeteInvalideException;
import ma.pfa.tourisme.commun.erreur.RessourceIntrouvableException;
import ma.pfa.tourisme.exploration.dto.LieuDetailDto;
import ma.pfa.tourisme.exploration.dto.LieuProximiteDto;
import ma.pfa.tourisme.exploration.entity.CategorieLieu;
import ma.pfa.tourisme.exploration.entity.Lieu;
import ma.pfa.tourisme.exploration.entity.Monument;
import ma.pfa.tourisme.exploration.entity.Ville;
import ma.pfa.tourisme.exploration.repository.LieuRepository;
import ma.pfa.tourisme.exploration.repository.LieuRepository.LieuProche;
import ma.pfa.tourisme.exploration.repository.VilleRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Lieux à proximité (EF-20) filtrés par catégorie (EF-21). Consultation publique. */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class LieuService {

    /** Filtre « Monuments » : les monuments n'ont pas de catégorie, ils sont reconnus par jointure. */
    public static final String FILTRE_MONUMENTS = "MONUMENT";
    public static final int RAYON_MIN = 100;
    public static final int RAYON_MAX = 50_000;
    public static final int TAILLE_MAX = 100;

    private final LieuRepository lieuRepository;
    private final VilleRepository villeRepository;
    private final Clock horloge;

    /**
     * Lieux autour de la position GPS, ou du centre de la ville choisie quand la position n'est pas connue.
     *
     * @param categorie une {@link CategorieLieu}, {@value #FILTRE_MONUMENTS}, ou null pour tout
     */
    public Page<LieuProximiteDto> aProximite(Double latitude, Double longitude, Long villeId, int rayon,
                                             String categorie, int page, int taille) {
        double[] centre = centre(latitude, longitude, villeId);
        if (rayon < RAYON_MIN || rayon > RAYON_MAX) {
            throw new RequeteInvalideException("Le rayon doit être compris entre %d et %d mètres."
                    .formatted(RAYON_MIN, RAYON_MAX));
        }
        boolean monuments = FILTRE_MONUMENTS.equalsIgnoreCase(categorie);
        String filtre = categorie == null || categorie.isBlank() || monuments ? null : categorieValide(categorie);
        PageRequest pagination = PageRequest.of(Math.max(page, 0), Math.min(Math.max(taille, 1), TAILLE_MAX));
        LocalDateTime maintenant = LocalDateTime.now(horloge);
        return lieuRepository.trouverAProximite(centre[0], centre[1], rayon, filtre, monuments, pagination)
                .map(l -> versDto(l, maintenant));
    }

    /** Détail d'un lieu, monument compris. */
    public LieuDetailDto consulter(Long id) {
        Lieu l = lieuRepository.findById(id)
                .orElseThrow(() -> new RessourceIntrouvableException("Lieu introuvable."));
        return new LieuDetailDto(l.getId(), l.getNom(), l.getCategorie(), l instanceof Monument, l.getAdresse(),
                l.getVille().getNom(), l.getLatitude(), l.getLongitude(), l.getHoraires(),
                Horaires.statut(l.getHoraires(), LocalDateTime.now(horloge)));
    }

    private double[] centre(Double latitude, Double longitude, Long villeId) {
        if (latitude != null && longitude != null) {
            if (latitude < -90 || latitude > 90 || longitude < -180 || longitude > 180) {
                throw new RequeteInvalideException("Coordonnées GPS invalides.");
            }
            return new double[] {latitude, longitude};
        }
        if (villeId != null) {
            Ville ville = villeRepository.findById(villeId)
                    .orElseThrow(() -> new RessourceIntrouvableException("Ville introuvable."));
            return new double[] {ville.getLatitude(), ville.getLongitude()};
        }
        throw new RequeteInvalideException("Indiquez une position (latitude et longitude) ou une ville.");
    }

    private static String categorieValide(String categorie) {
        try {
            return CategorieLieu.valueOf(categorie.toUpperCase()).name();
        } catch (IllegalArgumentException e) {
            throw new RequeteInvalideException("Catégorie inconnue : " + categorie + ".");
        }
    }

    private static LieuProximiteDto versDto(LieuProche l, LocalDateTime maintenant) {
        return new LieuProximiteDto(l.getId(), l.getNom(),
                l.getCategorie() == null ? null : CategorieLieu.valueOf(l.getCategorie()), l.getMonument(),
                l.getAdresse(), l.getLatitude(), l.getLongitude(), (int) Math.round(l.getDistance()),
                l.getHoraires(), Horaires.statut(l.getHoraires(), maintenant));
    }
}
