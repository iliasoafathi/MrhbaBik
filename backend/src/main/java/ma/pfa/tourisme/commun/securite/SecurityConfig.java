package ma.pfa.tourisme.commun.securite;

import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

/**
 * API stateless sécurisée par JWT : pas de session, pas de page de connexion, pas de Basic.
 * Visiteur = requête anonyme ; Voyageur / Administrateur = jeton valide.
 */
@Configuration
@EnableMethodSecurity
@EnableConfigurationProperties(JwtProperties.class)
public class SecurityConfig {

    /** Routes accessibles sans connexion. */
    private static final String[] ROUTES_PUBLIQUES = {
            "/api/auth/**",
            "/swagger-ui.html", "/swagger-ui/**", "/v3/api-docs/**",
            "/error",
    };

    /**
     * Consultations ouvertes aux visiteurs, en lecture seule (GET).
     */
    private static final String[] CONSULTATIONS_PUBLIQUES = {
            // M1 Tableau de bord (EF-06 à EF-11)
            "/api/tableau-de-bord",
            "/api/services-voyageurs",
            "/api/numeros-urgence",
            "/api/evenements", "/api/evenements/*",
            // M2 Planning
            "/api/villes",
            "/api/voyages/partages/*", // EF-19 : lien de partage public, en lecture seule
            // M3 Exploration (EF-20 à EF-23) ; les favoris (EF-24) restent réservés au Voyageur
            "/api/lieux/proximite", "/api/lieux/*",
            "/api/activites", "/api/activites/*",
            // M4 Reconnaissance (EF-27) : recherche manuelle et fiche culturelle
            "/api/monuments", "/api/monuments/*",
            // M5 Avis (EF-28) ; publier, modifier et supprimer restent réservés au Voyageur
            "/api/lieux/*/avis", "/api/lieux/*/avis/resume",
    };

    /** Actions publiques en POST : calculs, sans écriture en base pour un visiteur. */
    private static final String[] CALCULS_PUBLICS = {
            "/api/voyages/generer", // EF-15 : un visiteur génère un itinéraire sans le sauvegarder
            "/api/reconnaissances", // EF-25 à EF-27 : un visiteur scanne sans historique
    };

    @Bean
    SecurityFilterChain filtreSecurite(HttpSecurity http, JwtService jwtService,
                                              UtilisateurDetailsService utilisateurDetailsService) throws Exception {
        http
                .csrf(AbstractHttpConfigurer::disable)
                .formLogin(AbstractHttpConfigurer::disable)
                .httpBasic(AbstractHttpConfigurer::disable)
                .logout(AbstractHttpConfigurer::disable)
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(a -> a
                        .requestMatchers(ROUTES_PUBLIQUES).permitAll()
                        .requestMatchers(HttpMethod.GET, CONSULTATIONS_PUBLIQUES).permitAll()
                        .requestMatchers(HttpMethod.POST, CALCULS_PUBLICS).permitAll()
                        .requestMatchers("/api/admin/**").hasRole("ADMIN") // EF-31 à EF-33
                        .anyRequest().authenticated())
                .exceptionHandling(e -> e
                        .authenticationEntryPoint((req, rep, ex) -> ecrireErreur(rep,
                                HttpServletResponse.SC_UNAUTHORIZED, "NON_AUTHENTIFIE", "Authentification requise."))
                        .accessDeniedHandler((req, rep, ex) -> ecrireErreur(rep,
                                HttpServletResponse.SC_FORBIDDEN, "ACCES_REFUSE", "Accès refusé.")))
                .addFilterBefore(new JwtAuthFilter(jwtService, utilisateurDetailsService),
                        UsernamePasswordAuthenticationFilter.class);
        return http.build();
    }

    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    private static void ecrireErreur(HttpServletResponse reponse, int statut, String code, String message)
            throws IOException {
        reponse.setStatus(statut);
        reponse.setCharacterEncoding("UTF-8");
        reponse.setContentType(MediaType.APPLICATION_JSON_VALUE);
        reponse.getWriter().write("{\"code\":\"" + code + "\",\"message\":\"" + message + "\"}");
    }
}
