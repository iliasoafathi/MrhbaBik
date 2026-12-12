package ma.pfa.tourisme.compte.service;

import lombok.RequiredArgsConstructor;
import ma.pfa.tourisme.commun.erreur.RessourceIntrouvableException;
import ma.pfa.tourisme.compte.dto.ModificationProfilRequest;
import ma.pfa.tourisme.compte.dto.ProfilDto;
import ma.pfa.tourisme.compte.entity.Utilisateur;
import ma.pfa.tourisme.compte.entity.Voyageur;
import ma.pfa.tourisme.compte.repository.UtilisateurRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Consultation et modification du profil de l'utilisateur connecté. */
@Service
@RequiredArgsConstructor
public class ProfilService {

    private final UtilisateurRepository utilisateurRepository;

    @Transactional(readOnly = true)
    public ProfilDto consulterProfil(String email) {
        return ProfilDto.de(charger(email));
    }

    /** Nom et prénom pour tous ; langue et devise préférée pour un voyageur uniquement (ignorées sinon). */
    @Transactional
    public ProfilDto modifierProfil(String email, ModificationProfilRequest requete) {
        Utilisateur utilisateur = charger(email);
        utilisateur.setNom(requete.nom().trim());
        utilisateur.setPrenom(requete.prenom().trim());
        if (utilisateur instanceof Voyageur voyageur) {
            voyageur.setLangue(requete.langue());
            voyageur.setDevisePreferee(requete.devisePreferee());
        }
        return ProfilDto.de(utilisateur);
    }

    private Utilisateur charger(String email) {
        return utilisateurRepository.findByEmail(email)
                .orElseThrow(() -> new RessourceIntrouvableException("Compte introuvable."));
    }
}
