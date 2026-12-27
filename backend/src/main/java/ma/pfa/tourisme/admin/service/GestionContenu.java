package ma.pfa.tourisme.admin.service;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import ma.pfa.tourisme.commun.erreur.RequeteInvalideException;
import ma.pfa.tourisme.commun.erreur.RessourceIntrouvableException;
import ma.pfa.tourisme.exploration.entity.Ville;
import ma.pfa.tourisme.exploration.repository.VilleRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.transaction.annotation.Transactional;

/**
 * Gestion d'un type de contenu par l'administrateur (EF-31) : liste paginée, création, modification, suppression.
 *
 * @param <E> entité gérée, rattachée à une {@code ville}
 * @param <R> DTO d'entrée
 * @param <D> DTO de sortie
 */
@Transactional
public abstract class GestionContenu<E, R, D> {

    public static final int TAILLE_MAX = 50;

    private final JpaRepository<E, Long> repository;
    private final JpaSpecificationExecutor<E> recherche;
    private final VilleRepository villeRepository;
    private final String champLibelle;
    private final Sort tri;
    private final String introuvable;

    protected <T extends JpaRepository<E, Long> & JpaSpecificationExecutor<E>> GestionContenu(
            T repository, VilleRepository villeRepository, String champLibelle, Sort tri, String introuvable) {
        this.repository = repository;
        this.recherche = repository;
        this.villeRepository = villeRepository;
        this.champLibelle = champLibelle;
        this.tri = tri;
        this.introuvable = introuvable;
    }

    protected abstract E nouveau();

    /** Recopie la saisie validée dans l'entité. */
    protected abstract void appliquer(E entite, R requete);

    protected abstract D dto(E entite);

    /** Critères toujours appliqués à la liste. */
    protected List<Specification<E>> perimetre() {
        return List.of();
    }

    protected boolean gere(E entite) {
        return true;
    }

    protected void avantSuppression(E entite) {
    }

    protected ConflitContenuException conflitEnregistrement() {
        return new ConflitContenuException("CONFLIT", "Cet enregistrement entre en conflit avec d'autres données.");
    }

    protected ConflitContenuException conflitSuppression() {
        return new ConflitContenuException("CONFLIT", "Suppression impossible : cet élément est encore utilisé.");
    }

    @Transactional(readOnly = true)
    public Page<D> lister(String texte, Long villeId, int page, int taille) {
        List<Specification<E>> criteres = new ArrayList<>(perimetre());
        if (villeId != null) {
            criteres.add((e, q, cb) -> cb.equal(e.get("ville").get("id"), villeId));
        }
        if (texte != null && !texte.isBlank()) {
            String motif = "%" + texte.strip().toLowerCase(Locale.ROOT)
                    .replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_") + "%";
            criteres.add((e, q, cb) -> cb.like(cb.lower(e.get(champLibelle)), motif, '\\'));
        }
        PageRequest pagination = PageRequest.of(Math.max(page, 0), Math.min(Math.max(taille, 1), TAILLE_MAX), tri);
        return recherche.findAll(Specification.allOf(criteres), pagination).map(this::dto);
    }

    @Transactional(readOnly = true)
    public D consulter(Long id) {
        return dto(charger(id));
    }

    public D creer(R requete) {
        E entite = nouveau();
        appliquer(entite, requete);
        return dto(enregistrer(entite));
    }

    public D modifier(Long id, R requete) {
        E entite = charger(id);
        appliquer(entite, requete);
        return dto(enregistrer(entite));
    }

    public void supprimer(Long id) {
        E entite = charger(id);
        avantSuppression(entite);
        repository.delete(entite);
        vider();
    }

    private E enregistrer(E entite) {
        try {
            return repository.saveAndFlush(entite);
        } catch (DataIntegrityViolationException e) {
            throw conflitEnregistrement();
        }
    }

    private void vider() {
        try {
            repository.flush();
        } catch (DataIntegrityViolationException e) {
            throw conflitSuppression();
        }
    }

    /** @param id null accepté pour les contenus dont la ville est facultative */
    protected Ville ville(Long id) {
        if (id == null) {
            return null;
        }
        return villeRepository.findById(id).orElseThrow(() -> new RequeteInvalideException("Ville inconnue."));
    }

    private E charger(Long id) {
        return repository.findById(id).filter(this::gere)
                .orElseThrow(() -> new RessourceIntrouvableException(introuvable));
    }
}
