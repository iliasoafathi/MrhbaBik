package ma.pfa.tourisme.commun.geo;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.within;

import ma.pfa.tourisme.commun.erreur.RequeteInvalideException;
import org.junit.jupiter.api.Test;

class PositionTest {

    @Test
    void calculeLaDistanceEnMetres() {
        // Koutoubia – Tombeaux saadiens : 854 m d'après PostGIS
        assertThat(new Position(31.6237, -7.9936).distanceMetres(31.6173, -7.9886)).isCloseTo(854, within(5.0));
    }

    @Test
    void laPositionEstFacultativeMaisJamaisPartielleNiHorsLimites() {
        assertThat(Position.de(null, null)).isEmpty();
        assertThat(Position.de(31.6, -8.0)).contains(new Position(31.6, -8.0));
        assertThatThrownBy(() -> Position.de(31.6, null)).isInstanceOf(RequeteInvalideException.class);
        assertThatThrownBy(() -> Position.de(91.0, 0.0)).isInstanceOf(RequeteInvalideException.class);
        assertThatThrownBy(() -> Position.de(Double.NaN, 0.0)).isInstanceOf(RequeteInvalideException.class);
    }
}
