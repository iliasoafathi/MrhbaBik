package ma.pfa.tourisme.commun.securite;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.jsonwebtoken.security.WeakKeyException;
import java.time.Duration;
import org.junit.jupiter.api.Test;

class JwtServiceTest {

    private static final String SECRET = "secret-de-test-suffisamment-long-pour-hs256";

    private final JwtService jwtService = new JwtService(new JwtProperties(SECRET, Duration.ofHours(24)));

    @Test
    void genereUnJetonDontOnRelitLEmail() {
        String jeton = jwtService.generer("claire@exemple.ma", Role.VOYAGEUR);

        assertThat(jwtService.extraireEmail(jeton)).contains("claire@exemple.ma");
    }

    @Test
    void refuseUnJetonExpire() {
        JwtService expire = new JwtService(new JwtProperties(SECRET, Duration.ofMinutes(-5)));
        String jeton = expire.generer("claire@exemple.ma", Role.VOYAGEUR);

        assertThat(jwtService.extraireEmail(jeton)).isEmpty();
    }

    @Test
    void refuseUnJetonAltere() {
        String jeton = jwtService.generer("claire@exemple.ma", Role.VOYAGEUR);
        String[] parties = jeton.split("\\.");
        String signatureModifiee = parties[2].charAt(0) == 'A' ? "B" + parties[2].substring(1) : "A" + parties[2].substring(1);

        assertThat(jwtService.extraireEmail(parties[0] + "." + parties[1] + "." + signatureModifiee)).isEmpty();
    }

    @Test
    void refuseUnJetonSigneAvecUneAutreCle() {
        JwtService autre = new JwtService(new JwtProperties("une-autre-cle-secrete-tout-aussi-longue-!!", Duration.ofHours(1)));
        String jeton = autre.generer("claire@exemple.ma", Role.ADMIN);

        assertThat(jwtService.extraireEmail(jeton)).isEmpty();
    }

    @Test
    void refuseUnTexteQuiNEstPasUnJeton() {
        assertThat(jwtService.extraireEmail("pas-un-jeton")).isEmpty();
        assertThat(jwtService.extraireEmail("")).isEmpty();
    }

    @Test
    void refuseUnSecretTropCourt() {
        assertThatThrownBy(() -> new JwtService(new JwtProperties("trop-court", Duration.ofHours(1))))
                .isInstanceOf(WeakKeyException.class);
    }
}
