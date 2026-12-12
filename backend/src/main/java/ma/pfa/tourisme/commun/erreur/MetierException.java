package ma.pfa.tourisme.commun.erreur;

import lombok.Getter;
import org.springframework.http.HttpStatus;

/** Exception métier de base : porte le statut HTTP et le code renvoyés au client. */
@Getter
public abstract class MetierException extends RuntimeException {

    private final HttpStatus statut;
    private final String code;

    protected MetierException(HttpStatus statut, String code, String message) {
        super(message);
        this.statut = statut;
        this.code = code;
    }
}
