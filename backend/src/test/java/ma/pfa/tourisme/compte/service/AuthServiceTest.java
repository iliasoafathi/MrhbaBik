package ma.pfa.tourisme.compte.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;
import ma.pfa.tourisme.commun.entity.Devise;
import ma.pfa.tourisme.commun.erreur.RequeteInvalideException;
import ma.pfa.tourisme.commun.securite.JwtService;
import ma.pfa.tourisme.commun.securite.Role;
import ma.pfa.tourisme.compte.dto.AuthResponse;
import ma.pfa.tourisme.compte.dto.ConnexionRequest;
import ma.pfa.tourisme.compte.dto.InscriptionRequest;
import ma.pfa.tourisme.compte.entity.Administrateur;
import ma.pfa.tourisme.compte.entity.Voyageur;
import ma.pfa.tourisme.compte.repository.UtilisateurRepository;
import ma.pfa.tourisme.compte.repository.VoyageurRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UtilisateurRepository utilisateurRepository;
    @Mock
    private VoyageurRepository voyageurRepository;
    @Mock
    private PasswordEncoder passwordEncoder;
    @Mock
    private JwtService jwtService;

    @InjectMocks
    private AuthService authService;

    @Test
    void sInscrireCreeUnVoyageurAvecMotDePasseHacheEtRenvoieUnJeton() {
        var requete = new InscriptionRequest(" Martin ", "Claire", " Claire@Exemple.MA ", "motdepasse1", "fr", Devise.EUR);
        when(utilisateurRepository.existsByEmail("claire@exemple.ma")).thenReturn(false);
        when(passwordEncoder.encode("motdepasse1")).thenReturn("HACHE");
        when(voyageurRepository.saveAndFlush(any(Voyageur.class))).thenAnswer(i -> i.getArgument(0));
        when(jwtService.generer("claire@exemple.ma", Role.VOYAGEUR)).thenReturn("JETON");

        AuthResponse reponse = authService.sInscrire(requete);

        ArgumentCaptor<Voyageur> captor = ArgumentCaptor.forClass(Voyageur.class);
        verify(voyageurRepository).saveAndFlush(captor.capture());
        Voyageur enregistre = captor.getValue();
        assertThat(enregistre.getEmail()).isEqualTo("claire@exemple.ma");
        assertThat(enregistre.getNom()).isEqualTo("Martin");
        assertThat(enregistre.getMotDePasseHash()).isEqualTo("HACHE");
        assertThat(enregistre.getDateInscription()).isNotNull();
        assertThat(enregistre.getDevisePreferee()).isEqualTo(Devise.EUR);

        assertThat(reponse.token()).isEqualTo("JETON");
        assertThat(reponse.profil().role()).isEqualTo(Role.VOYAGEUR);
        assertThat(reponse.profil().email()).isEqualTo("claire@exemple.ma");
    }

    @Test
    void sInscrireRefuseUnEmailDejaUtilise() {
        var requete = new InscriptionRequest("Martin", "Claire", "claire@exemple.ma", "motdepasse1", null, null);
        when(utilisateurRepository.existsByEmail("claire@exemple.ma")).thenReturn(true);

        assertThatThrownBy(() -> authService.sInscrire(requete)).isInstanceOf(EmailDejaUtiliseException.class);
        verify(voyageurRepository, never()).saveAndFlush(any());
    }

    @Test
    void sInscrireTransformeUneInscriptionConcurrenteEnEmailDejaUtilise() {
        var requete = new InscriptionRequest("Martin", "Claire", "claire@exemple.ma", "motdepasse1", null, null);
        when(utilisateurRepository.existsByEmail("claire@exemple.ma")).thenReturn(false);
        when(passwordEncoder.encode("motdepasse1")).thenReturn("HACHE");
        when(voyageurRepository.saveAndFlush(any(Voyageur.class)))
                .thenThrow(new DataIntegrityViolationException("uk_utilisateur_email"));

        assertThatThrownBy(() -> authService.sInscrire(requete)).isInstanceOf(EmailDejaUtiliseException.class);
    }

    @Test
    void sInscrireRefuseUnMotDePasseDePlusDe72Octets() {
        // 40 caractères accentués = 80 octets UTF-8, sous la limite @Size de 72 caractères.
        String motDePasse = "é".repeat(40);
        var requete = new InscriptionRequest("Martin", "Claire", "claire@exemple.ma", motDePasse, null, null);
        when(utilisateurRepository.existsByEmail("claire@exemple.ma")).thenReturn(false);

        assertThatThrownBy(() -> authService.sInscrire(requete)).isInstanceOf(RequeteInvalideException.class);
        verify(passwordEncoder, never()).encode(any());
    }

    @Test
    void seConnecterRefuseUnMotDePasseDePlusDe72OctetsSansAppelerBCrypt() {
        assertThatThrownBy(() -> authService.seConnecter(new ConnexionRequest("claire@exemple.ma", "é".repeat(40))))
                .isInstanceOf(IdentifiantsInvalidesException.class);
        verify(passwordEncoder, never()).matches(any(), any());
    }

    @Test
    void seConnecterAvecDesIdentifiantsValidesRenvoieUnJetonEtLeRole() {
        Administrateur admin = new Administrateur();
        admin.setEmail("admin@tourisme.ma");
        admin.setMotDePasseHash("HACHE");
        when(utilisateurRepository.findByEmail("admin@tourisme.ma")).thenReturn(Optional.of(admin));
        when(passwordEncoder.matches("Admin123!", "HACHE")).thenReturn(true);
        when(jwtService.generer("admin@tourisme.ma", Role.ADMIN)).thenReturn("JETON");

        AuthResponse reponse = authService.seConnecter(new ConnexionRequest(" ADMIN@tourisme.ma", "Admin123!"));

        assertThat(reponse.token()).isEqualTo("JETON");
        assertThat(reponse.profil().role()).isEqualTo(Role.ADMIN);
    }

    @Test
    void seConnecterRefuseUnMauvaisMotDePasse() {
        Voyageur voyageur = new Voyageur();
        voyageur.setEmail("claire@exemple.ma");
        voyageur.setMotDePasseHash("HACHE");
        when(utilisateurRepository.findByEmail("claire@exemple.ma")).thenReturn(Optional.of(voyageur));
        when(passwordEncoder.matches("faux", "HACHE")).thenReturn(false);

        assertThatThrownBy(() -> authService.seConnecter(new ConnexionRequest("claire@exemple.ma", "faux")))
                .isInstanceOf(IdentifiantsInvalidesException.class);
        verify(jwtService, never()).generer(any(), any());
    }

    @Test
    void seConnecterRefuseUnEmailInconnu() {
        when(utilisateurRepository.findByEmail("inconnu@exemple.ma")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> authService.seConnecter(new ConnexionRequest("inconnu@exemple.ma", "x")))
                .isInstanceOf(IdentifiantsInvalidesException.class);
    }
}
