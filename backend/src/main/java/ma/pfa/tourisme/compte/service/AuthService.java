package ma.pfa.tourisme.compte.service;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.Locale;
import lombok.RequiredArgsConstructor;
import ma.pfa.tourisme.commun.erreur.RequeteInvalideException;
import ma.pfa.tourisme.commun.securite.JwtService;
import ma.pfa.tourisme.commun.securite.Role;
import ma.pfa.tourisme.compte.dto.AuthResponse;
import ma.pfa.tourisme.compte.dto.ConnexionRequest;
import ma.pfa.tourisme.compte.dto.InscriptionRequest;
import ma.pfa.tourisme.compte.dto.ProfilDto;
import ma.pfa.tourisme.compte.entity.Utilisateur;
import ma.pfa.tourisme.compte.entity.Voyageur;
import ma.pfa.tourisme.compte.repository.UtilisateurRepository;
import ma.pfa.tourisme.compte.repository.VoyageurRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Inscription (création d'un Voyageur) et connexion ; la déconnexion est côté client (API stateless). */
@Service
@RequiredArgsConstructor
public class AuthService {

    /** BCrypt ne prend en compte que 72 octets (et refuse davantage) : limite en octets UTF-8, pas en caractères. */
    static final int OCTETS_MAX_MOT_DE_PASSE = 72;

    private final UtilisateurRepository utilisateurRepository;
    private final VoyageurRepository voyageurRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    @Transactional
    public AuthResponse sInscrire(InscriptionRequest requete) {
        String email = normaliser(requete.email());
        if (utilisateurRepository.existsByEmail(email)) {
            throw new EmailDejaUtiliseException();
        }
        if (tropLong(requete.motDePasse())) {
            throw new RequeteInvalideException("Le mot de passe dépasse 72 octets (caractères accentués comptés double).");
        }
        Voyageur voyageur = new Voyageur();
        voyageur.setNom(requete.nom().trim());
        voyageur.setPrenom(requete.prenom().trim());
        voyageur.setEmail(email);
        voyageur.setMotDePasseHash(passwordEncoder.encode(requete.motDePasse()));
        voyageur.setDateInscription(LocalDateTime.now());
        voyageur.setLangue(requete.langue());
        voyageur.setDevisePreferee(requete.devisePreferee());
        try {
            // saveAndFlush : une inscription simultanée avec le même email échoue ici (uk_utilisateur_email).
            return reponse(voyageurRepository.saveAndFlush(voyageur));
        } catch (DataIntegrityViolationException e) {
            throw new EmailDejaUtiliseException();
        }
    }

    @Transactional(readOnly = true)
    public AuthResponse seConnecter(ConnexionRequest requete) {
        if (tropLong(requete.motDePasse())) {
            throw new IdentifiantsInvalidesException();
        }
        Utilisateur utilisateur = utilisateurRepository.findByEmail(normaliser(requete.email()))
                .filter(u -> passwordEncoder.matches(requete.motDePasse(), u.getMotDePasseHash()))
                .orElseThrow(IdentifiantsInvalidesException::new);
        return reponse(utilisateur);
    }

    private AuthResponse reponse(Utilisateur utilisateur) {
        String jeton = jwtService.generer(utilisateur.getEmail(), Role.de(utilisateur));
        return new AuthResponse(jeton, ProfilDto.de(utilisateur));
    }

    private static boolean tropLong(String motDePasse) {
        return motDePasse.getBytes(StandardCharsets.UTF_8).length > OCTETS_MAX_MOT_DE_PASSE;
    }

    private static String normaliser(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }
}
