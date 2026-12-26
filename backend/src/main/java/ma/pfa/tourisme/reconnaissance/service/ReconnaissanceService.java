package ma.pfa.tourisme.reconnaissance.service;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import ma.pfa.tourisme.commun.ia.CandidatMonument;
import ma.pfa.tourisme.commun.ia.ResultatReconnaissance;
import ma.pfa.tourisme.commun.ia.ServiceIa;
import ma.pfa.tourisme.compte.repository.VoyageurRepository;
import ma.pfa.tourisme.exploration.entity.Monument;
import ma.pfa.tourisme.exploration.service.MonumentService;
import ma.pfa.tourisme.exploration.service.MonumentsProches;
import ma.pfa.tourisme.reconnaissance.dto.ReconnaissanceDto;
import ma.pfa.tourisme.reconnaissance.dto.StatutReconnaissance;
import ma.pfa.tourisme.reconnaissance.entity.ReconnaissanceMonument;
import ma.pfa.tourisme.reconnaissance.repository.ReconnaissanceMonumentRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.TransactionException;

/**
 * Reconnaissance d'un monument (EF-26, EF-27) : candidats proches, appel à service-ia, fiche ou suggestions.
 * Volontairement sans transaction : l'appel à l'IA (jusqu'à 10 s) ne doit pas occuper une connexion à la base.
 */
@Service
@RequiredArgsConstructor
public class ReconnaissanceService {

    private static final Logger LOG = LoggerFactory.getLogger(ReconnaissanceService.class);

    private final MonumentService monumentService;
    private final ServiceIa serviceIa;
    private final ReconnaissanceMonumentRepository reconnaissanceRepository;
    private final VoyageurRepository voyageurRepository;
    private final Clock horloge;

    /**
     * @param villeId ville choisie, utilisée seulement sans position GPS
     * @param email   compte connecté, ou null pour un visiteur (aucun enregistrement)
     */
    public ReconnaissanceDto reconnaitre(byte[] photo, Double latitude, Double longitude, Long villeId, String email) {
        FormatPhoto.verifier(photo);
        MonumentsProches proches = monumentService.rechercherMonumentsProches(latitude, longitude, villeId);
        if (proches.estVide()) {
            return new ReconnaissanceDto(StatutReconnaissance.AUCUN_MONUMENT_PROCHE, null, null, List.of());
        }

        List<Monument> monuments = proches.monuments();
        Optional<ResultatReconnaissance> resultat =
                serviceIa.reconnaitre(photo, proches.liste().stream().map(CandidatMonument::depuis).toList());
        if (resultat.isEmpty()) {
            return new ReconnaissanceDto(StatutReconnaissance.SERVICE_INDISPONIBLE, null, null,
                    monumentService.versDtos(proches));
        }

        double score = resultat.get().scoreConfiance();
        ReconnaissanceMonument reconnaissance = new ReconnaissanceMonument();
        reconnaissance.setDate(LocalDateTime.now(horloge));
        reconnaissance.setScoreConfiance(score);
        reconnaissance.setLatitude(latitude);
        reconnaissance.setLongitude(longitude);
        Monument identifie = reconnaissance.identifier(resultat.get().codeMonument(), monuments);
        enregistrerReconnaissance(reconnaissance, email);

        return identifie == null
                ? new ReconnaissanceDto(StatutReconnaissance.NON_RECONNU, score, null, monumentService.versDtos(proches))
                : new ReconnaissanceDto(StatutReconnaissance.RECONNU, score, monumentService.versFiche(identifie),
                        List.of());
    }

    /**
     * Historique du voyageur connecté uniquement : ni visiteur, ni administrateur. La photo n'est pas conservée.
     * Un échec d'écriture est journalisé sans faire perdre le résultat de la reconnaissance.
     */
    private void enregistrerReconnaissance(ReconnaissanceMonument reconnaissance, String email) {
        if (email == null) {
            return;
        }
        try {
            voyageurRepository.findByEmail(email).ifPresent(voyageur -> {
                reconnaissance.setVoyageur(voyageur);
                reconnaissanceRepository.save(reconnaissance);
            });
        } catch (DataAccessException | TransactionException e) {
            LOG.warn("Reconnaissance non enregistrée dans l'historique : {}", e.getMessage());
        }
    }
}
