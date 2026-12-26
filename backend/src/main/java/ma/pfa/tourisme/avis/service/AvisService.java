package ma.pfa.tourisme.avis.service;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import ma.pfa.tourisme.avis.dto.AvisDto;
import ma.pfa.tourisme.avis.dto.AvisPublieDto;
import ma.pfa.tourisme.avis.dto.ResumeAvisDto;
import ma.pfa.tourisme.avis.entity.Avis;
import ma.pfa.tourisme.avis.entity.Sentiment;
import ma.pfa.tourisme.avis.repository.AvisRepository;
import ma.pfa.tourisme.commun.erreur.RessourceIntrouvableException;
import ma.pfa.tourisme.commun.ia.ResultatSentiment;
import ma.pfa.tourisme.commun.ia.ServiceIa;
import ma.pfa.tourisme.compte.entity.Voyageur;
import ma.pfa.tourisme.compte.repository.VoyageurRepository;
import ma.pfa.tourisme.exploration.entity.Lieu;
import ma.pfa.tourisme.exploration.repository.LieuRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

/**
 * Avis d'un lieu ou d'un monument (EF-28 à EF-30).
 * Volontairement sans transaction : l'appel à l'IA (jusqu'à 10 s) ne doit pas occuper une connexion à la base.
 */
@Service
@RequiredArgsConstructor
public class AvisService {

    public static final int TAILLE_MAX = 50;

    private static final Sort PLUS_RECENTS = Sort.by(Sort.Direction.DESC, "date", "id");

    private final AvisRepository avisRepository;
    private final LieuRepository lieuRepository;
    private final VoyageurRepository voyageurRepository;
    private final ServiceIa serviceIa;
    private final Clock horloge;

    /** @param sentiment filtre, ou null pour tous les avis (y compris non analysés) */
    public Page<AvisDto> consulter(Long lieuId, Sentiment sentiment, int page, int taille) {
        verifierLieu(lieuId);
        PageRequest pagination =
                PageRequest.of(Math.max(page, 0), Math.min(Math.max(taille, 1), TAILLE_MAX), PLUS_RECENTS);
        Page<Avis> avis = sentiment == null
                ? avisRepository.findByLieuId(lieuId, pagination)
                : avisRepository.findByLieuIdAndSentiment(lieuId, sentiment, pagination);
        return avis.map(AvisDto::depuis);
    }

    public ResumeAvisDto resumer(Long lieuId) {
        verifierLieu(lieuId);
        return avisRepository.resumer(lieuId);
    }

    public Optional<AvisDto> monAvis(String email, Long lieuId) {
        verifierLieu(lieuId);
        return avisRepository.findByVoyageurIdAndLieuId(voyageur(email).getId(), lieuId).map(AvisDto::depuis);
    }

    /** EF-29. Si l'IA est indisponible, l'avis est publié sans sentiment : {@link ReanalyseAvis} le complétera. */
    public AvisPublieDto publierAvis(String email, Long lieuId, String texte, int note) {
        Voyageur voyageur = voyageur(email);
        Lieu lieu = lieuRepository.findById(lieuId).orElseThrow(AvisService::lieuIntrouvable);
        if (avisRepository.existsByVoyageurIdAndLieuId(voyageur.getId(), lieuId)) {
            throw new AvisDejaPublieException();
        }
        Avis avis = new Avis();
        avis.setVoyageur(voyageur);
        avis.setLieu(lieu);
        avis.setTexte(texte);
        avis.setNote(note);
        avis.setDate(LocalDateTime.now(horloge));
        analyser(avis);
        try {
            avisRepository.save(avis);
        } catch (DataIntegrityViolationException e) {
            // Double envoi simultané : la contrainte d'unicité a refusé le second.
            if (avisRepository.existsByVoyageurIdAndLieuId(voyageur.getId(), lieuId)) {
                throw new AvisDejaPublieException();
            }
            throw e;
        }
        return publie(avis, lieuId);
    }

    /** La date de publication est conservée. Un texte inchangé et déjà analysé n'est pas renvoyé à l'IA. */
    public AvisPublieDto modifier(String email, Long avisId, String texte, int note) {
        Avis avis = avisDuVoyageur(email, avisId);
        boolean aAnalyser = avis.getSentiment() == null || !avis.getTexte().equals(texte);
        avis.setTexte(texte);
        avis.setNote(note);
        if (aAnalyser) {
            analyser(avis);
        }
        if (avisRepository.modifier(avisId, note, texte, avis.getSentiment(), avis.getScoreSentiment()) == 0) {
            throw avisIntrouvable();
        }
        return publie(avis, avis.getLieu().getId());
    }

    /** EF-30 */
    public void supprimer(String email, Long avisId) {
        avisRepository.deleteById(avisDuVoyageur(email, avisId).getId());
    }

    private void analyser(Avis avis) {
        Optional<ResultatSentiment> resultat = serviceIa.analyserSentiment(avis.getTexte());
        avis.setSentiment(resultat.map(ResultatSentiment::sentiment).orElse(null));
        avis.setScoreSentiment(resultat.map(ResultatSentiment::score).orElse(null));
    }

    private AvisPublieDto publie(Avis avis, Long lieuId) {
        return new AvisPublieDto(AvisDto.depuis(avis), avisRepository.resumer(lieuId));
    }

    private Avis avisDuVoyageur(String email, Long avisId) {
        Voyageur voyageur = voyageur(email);
        Avis avis = avisRepository.findAvecVoyageurEtLieuById(avisId).orElseThrow(AvisService::avisIntrouvable);
        if (!avis.getVoyageur().getId().equals(voyageur.getId())) {
            throw new AvisAutruiException();
        }
        return avis;
    }

    private Voyageur voyageur(String email) {
        return voyageurRepository.findByEmail(email)
                .orElseThrow(() -> new RessourceIntrouvableException("Compte voyageur introuvable."));
    }

    private void verifierLieu(Long lieuId) {
        if (!lieuRepository.existsById(lieuId)) {
            throw lieuIntrouvable();
        }
    }

    private static RessourceIntrouvableException lieuIntrouvable() {
        return new RessourceIntrouvableException("Lieu introuvable.");
    }

    private static RessourceIntrouvableException avisIntrouvable() {
        return new RessourceIntrouvableException("Avis introuvable.");
    }
}
