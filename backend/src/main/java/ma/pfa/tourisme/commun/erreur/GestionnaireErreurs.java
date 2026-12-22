package ma.pfa.tourisme.commun.erreur;

import java.util.stream.Collectors;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.ErrorResponse;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.MultipartException;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/** Traduit les exceptions en réponses JSON {@code {code, message}}. */
@Slf4j
@RestControllerAdvice
public class GestionnaireErreurs {

    @ExceptionHandler(MetierException.class)
    public ResponseEntity<ErreurDto> metier(MetierException e) {
        return ResponseEntity.status(e.getStatut()).body(new ErreurDto(e.getCode(), e.getMessage()));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErreurDto> validation(MethodArgumentNotValidException e) {
        String message = e.getBindingResult().getFieldErrors().stream()
                .map(f -> f.getField() + " : " + f.getDefaultMessage())
                .collect(Collectors.joining(" ; "));
        return ResponseEntity.badRequest().body(new ErreurDto("VALIDATION", message));
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ErreurDto> illisible(HttpMessageNotReadableException e) {
        return ResponseEntity.badRequest().body(new ErreurDto("REQUETE_INVALIDE", "Corps de requête invalide."));
    }

    /** Paramètre de requête mal typé (ex. lat=abc, type=INCONNU). */
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ErreurDto> parametreInvalide(MethodArgumentTypeMismatchException e) {
        return ResponseEntity.badRequest()
                .body(new ErreurDto("REQUETE_INVALIDE", "Paramètre invalide : " + e.getName() + "."));
    }

    /** Fichier refusé par Spring avant d'atteindre le contrôleur (ENF-09). */
    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ResponseEntity<ErreurDto> fichierTropLourd(MaxUploadSizeExceededException e) {
        return ResponseEntity.status(413).body(new ErreurDto("FICHIER_TROP_LOURD", "La photo dépasse 5 Mo."));
    }

    /** Envoi de fichier mal formé ou interrompu. */
    @ExceptionHandler(MultipartException.class)
    public ResponseEntity<ErreurDto> envoiIllisible(MultipartException e) {
        return ResponseEntity.badRequest().body(new ErreurDto("REQUETE_INVALIDE", "Envoi de la photo illisible."));
    }

    /** Refus levé par {@code @PreAuthorize} : l'utilisateur est connecté mais n'a pas le rôle requis. */
    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ErreurDto> accesRefuse(AccessDeniedException e) {
        return ResponseEntity.status(HttpStatus.FORBIDDEN).body(new ErreurDto("ACCES_REFUSE", "Accès refusé."));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErreurDto> inattendue(Exception e) {
        // Exceptions MVC standard (404 route inconnue, 405, paramètre manquant...) : garder leur statut.
        if (e instanceof ErrorResponse erreurMvc) {
            HttpStatusCode statut = erreurMvc.getStatusCode();
            return ResponseEntity.status(statut).body(new ErreurDto("HTTP_" + statut.value(), erreurMvc.getBody().getDetail()));
        }
        log.error("Erreur inattendue", e);
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(new ErreurDto("ERREUR_INTERNE", "Une erreur inattendue est survenue."));
    }
}
