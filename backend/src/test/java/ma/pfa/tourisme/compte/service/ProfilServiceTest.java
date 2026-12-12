package ma.pfa.tourisme.compte.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

import java.util.Optional;
import ma.pfa.tourisme.commun.entity.Devise;
import ma.pfa.tourisme.commun.erreur.RessourceIntrouvableException;
import ma.pfa.tourisme.commun.securite.Role;
import ma.pfa.tourisme.compte.dto.ModificationProfilRequest;
import ma.pfa.tourisme.compte.dto.ProfilDto;
import ma.pfa.tourisme.compte.entity.Administrateur;
import ma.pfa.tourisme.compte.entity.Voyageur;
import ma.pfa.tourisme.compte.repository.UtilisateurRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ProfilServiceTest {

    @Mock
    private UtilisateurRepository utilisateurRepository;

    @InjectMocks
    private ProfilService profilService;

    private static Voyageur voyageur() {
        Voyageur v = new Voyageur();
        v.setId(1L);
        v.setNom("Martin");
        v.setPrenom("Claire");
        v.setEmail("claire@exemple.ma");
        v.setLangue("fr");
        v.setDevisePreferee(Devise.EUR);
        return v;
    }

    @Test
    void consulterProfilRenvoieLeProfilDuVoyageur() {
        when(utilisateurRepository.findByEmail("claire@exemple.ma")).thenReturn(Optional.of(voyageur()));

        ProfilDto profil = profilService.consulterProfil("claire@exemple.ma");

        assertThat(profil.nom()).isEqualTo("Martin");
        assertThat(profil.role()).isEqualTo(Role.VOYAGEUR);
        assertThat(profil.devisePreferee()).isEqualTo(Devise.EUR);
    }

    @Test
    void consulterProfilEchoueSiLeCompteNExistePlus() {
        when(utilisateurRepository.findByEmail("disparu@exemple.ma")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> profilService.consulterProfil("disparu@exemple.ma"))
                .isInstanceOf(RessourceIntrouvableException.class);
    }

    @Test
    void modifierProfilMetAJourNomPrenomLangueEtDeviseDuVoyageur() {
        Voyageur v = voyageur();
        when(utilisateurRepository.findByEmail("claire@exemple.ma")).thenReturn(Optional.of(v));

        ProfilDto profil = profilService.modifierProfil("claire@exemple.ma",
                new ModificationProfilRequest(" Dupont ", "Claire", "en", Devise.USD));

        assertThat(v.getNom()).isEqualTo("Dupont");
        assertThat(v.getLangue()).isEqualTo("en");
        assertThat(v.getDevisePreferee()).isEqualTo(Devise.USD);
        assertThat(profil.devisePreferee()).isEqualTo(Devise.USD);
    }

    @Test
    void modifierProfilDUnAdministrateurIgnoreLangueEtDevise() {
        Administrateur admin = new Administrateur();
        admin.setEmail("admin@tourisme.ma");
        admin.setNom("Admin");
        admin.setPrenom("Plateforme");
        when(utilisateurRepository.findByEmail("admin@tourisme.ma")).thenReturn(Optional.of(admin));

        ProfilDto profil = profilService.modifierProfil("admin@tourisme.ma",
                new ModificationProfilRequest("Nouveau", "Nom", "en", Devise.USD));

        assertThat(admin.getNom()).isEqualTo("Nouveau");
        assertThat(profil.role()).isEqualTo(Role.ADMIN);
        assertThat(profil.langue()).isNull();
        assertThat(profil.devisePreferee()).isNull();
    }

    @Test
    void modifierProfilEchoueSiLeCompteNExistePlus() {
        when(utilisateurRepository.findByEmail("disparu@exemple.ma")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> profilService.modifierProfil("disparu@exemple.ma",
                new ModificationProfilRequest("A", "B", null, null)))
                .isInstanceOf(RessourceIntrouvableException.class);
    }
}
