package ma.pfa.tourisme.commun.securite;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.http.HttpHeaders;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Authentifie la requête à partir de l'en-tête {@code Authorization: Bearer <jeton>}.
 * Un jeton absent ou invalide laisse la requête anonyme : la configuration décide ensuite (401 si protégée).
 * Volontairement pas un {@code @Component}, pour ne pas être enregistré une seconde fois comme filtre servlet.
 */
public class JwtAuthFilter extends OncePerRequestFilter {

    private static final String PREFIXE = "Bearer ";

    private final JwtService jwtService;
    private final UserDetailsService userDetailsService;

    public JwtAuthFilter(JwtService jwtService, UserDetailsService userDetailsService) {
        this.jwtService = jwtService;
        this.userDetailsService = userDetailsService;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest requete, HttpServletResponse reponse, FilterChain chaine)
            throws ServletException, IOException {
        String entete = requete.getHeader(HttpHeaders.AUTHORIZATION);
        if (entete != null && entete.startsWith(PREFIXE)
                && SecurityContextHolder.getContext().getAuthentication() == null) {
            jwtService.extraireEmail(entete.substring(PREFIXE.length())).ifPresent(email -> authentifier(email, requete));
        }
        chaine.doFilter(requete, reponse);
    }

    private void authentifier(String email, HttpServletRequest requete) {
        try {
            UserDetails utilisateur = userDetailsService.loadUserByUsername(email);
            var authentification = UsernamePasswordAuthenticationToken.authenticated(
                    utilisateur, null, utilisateur.getAuthorities());
            authentification.setDetails(new WebAuthenticationDetailsSource().buildDetails(requete));
            SecurityContextHolder.getContext().setAuthentication(authentification);
        } catch (UsernameNotFoundException e) {
            // Compte supprimé depuis l'émission du jeton : la requête reste anonyme.
        }
    }
}
