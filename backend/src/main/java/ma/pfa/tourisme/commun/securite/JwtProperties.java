package ma.pfa.tourisme.commun.securite;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Paramètres du jeton JWT ({@code app.jwt.*}).
 *
 * @param secret     clé HMAC-SHA, au moins 32 octets (variable d'environnement {@code JWT_SECRET} en production)
 * @param expiration durée de validité du jeton
 */
@ConfigurationProperties(prefix = "app.jwt")
public record JwtProperties(String secret, Duration expiration) {
}
