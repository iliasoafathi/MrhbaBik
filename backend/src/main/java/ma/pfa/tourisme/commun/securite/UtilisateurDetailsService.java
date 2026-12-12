package ma.pfa.tourisme.commun.securite;

import lombok.RequiredArgsConstructor;
import ma.pfa.tourisme.compte.entity.Utilisateur;
import ma.pfa.tourisme.compte.repository.UtilisateurRepository;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Charge un compte par email ; le rôle est déduit du type de compte. */
@Service
@RequiredArgsConstructor
public class UtilisateurDetailsService implements UserDetailsService {

    private final UtilisateurRepository utilisateurRepository;

    @Override
    @Transactional(readOnly = true)
    public UserDetails loadUserByUsername(String email) {
        Utilisateur utilisateur = utilisateurRepository.findByEmail(email)
                .orElseThrow(() -> new UsernameNotFoundException("Compte introuvable"));
        return User.withUsername(utilisateur.getEmail())
                .password(utilisateur.getMotDePasseHash())
                .authorities(Role.de(utilisateur).autorite())
                .build();
    }
}
