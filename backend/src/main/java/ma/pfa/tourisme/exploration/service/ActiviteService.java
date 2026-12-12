package ma.pfa.tourisme.exploration.service;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import lombok.RequiredArgsConstructor;
import ma.pfa.tourisme.commun.erreur.RequeteInvalideException;
import ma.pfa.tourisme.commun.erreur.RessourceIntrouvableException;
import ma.pfa.tourisme.exploration.dto.ActiviteDto;
import ma.pfa.tourisme.exploration.dto.ActiviteResumeDto;
import ma.pfa.tourisme.exploration.entity.Activite;
import ma.pfa.tourisme.exploration.entity.TypeActivite;
import ma.pfa.tourisme.exploration.repository.ActiviteRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Catalogue d'activités (EF-22) et détail avec lien de réservation partenaire (EF-23). Consultation publique. */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ActiviteService {

    public static final int TAILLE_MAX = 50;

    private final ActiviteRepository activiteRepository;

    public Page<ActiviteResumeDto> rechercher(Long villeId, TypeActivite type, Double prixMax, String recherche,
                                              int page, int taille) {
        if (prixMax != null && prixMax < 0) {
            throw new RequeteInvalideException("Le prix maximum ne peut pas être négatif.");
        }
        List<Specification<Activite>> criteres = new ArrayList<>();
        if (villeId != null) {
            criteres.add((a, q, cb) -> cb.equal(a.get("ville").get("id"), villeId));
        }
        if (type != null) {
            criteres.add((a, q, cb) -> cb.equal(a.get("type"), type));
        }
        if (prixMax != null) {
            criteres.add((a, q, cb) -> cb.le(a.get("prix"), prixMax));
        }
        if (recherche != null && !recherche.isBlank()) {
            criteres.add(texte(recherche));
        }
        Specification<Activite> spec = Specification.allOf(criteres);
        PageRequest pagination = PageRequest.of(Math.max(page, 0), Math.min(Math.max(taille, 1), TAILLE_MAX),
                Sort.by("titre", "id"));
        return activiteRepository.findAll(spec, pagination)
                .map(a -> new ActiviteResumeDto(a.getId(), a.getTitre(), a.getType(), a.getPrix(), a.getDevise(),
                        a.getVille().getNom(), a.getPartenaire().getNom()));
    }

    public ActiviteDto consulter(Long id) {
        Activite a = activiteRepository.findWithVilleAndPartenaireById(id)
                .orElseThrow(() -> new RessourceIntrouvableException("Activité introuvable."));
        return new ActiviteDto(a.getId(), a.getTitre(), a.getType(), a.getDescription(), a.getPrix(), a.getDevise(),
                a.getVille().getId(), a.getVille().getNom(), a.getPartenaire().getNom(), a.getLienReservation());
    }

    /** Recherche insensible à la casse dans le titre et la description. */
    private static Specification<Activite> texte(String recherche) {
        String motif = "%" + recherche.trim().toLowerCase(Locale.ROOT)
                .replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_") + "%";
        return (a, q, cb) -> cb.or(
                cb.like(cb.lower(a.get("titre")), motif, '\\'),
                cb.like(cb.lower(a.get("description")), motif, '\\'));
    }
}
