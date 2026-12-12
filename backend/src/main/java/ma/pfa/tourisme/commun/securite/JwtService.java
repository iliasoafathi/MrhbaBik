package ma.pfa.tourisme.commun.securite;

import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.JwtParser;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;
import java.util.Optional;
import javax.crypto.SecretKey;
import org.springframework.stereotype.Service;

/** Génère et valide les jetons JWT (HMAC-SHA, sujet = email, claim {@code role}). */
@Service
public class JwtService {

    private static final String CLAIM_ROLE = "role";

    private final SecretKey cle;
    private final Duration expiration;
    private final JwtParser parser;

    public JwtService(JwtProperties proprietes) {
        this.cle = Keys.hmacShaKeyFor(proprietes.secret().getBytes(StandardCharsets.UTF_8));
        this.expiration = proprietes.expiration();
        this.parser = Jwts.parser().verifyWith(cle).build();
    }

    public String generer(String email, Role role) {
        Instant maintenant = Instant.now();
        return Jwts.builder()
                .subject(email)
                .claim(CLAIM_ROLE, role.name())
                .issuedAt(Date.from(maintenant))
                .expiration(Date.from(maintenant.plus(expiration)))
                .signWith(cle)
                .compact();
    }

    /** Email porté par un jeton valide (signature correcte, non expiré) ; vide sinon. */
    public Optional<String> extraireEmail(String jeton) {
        try {
            return Optional.ofNullable(parser.parseSignedClaims(jeton).getPayload().getSubject());
        } catch (JwtException | IllegalArgumentException e) {
            return Optional.empty();
        }
    }
}
