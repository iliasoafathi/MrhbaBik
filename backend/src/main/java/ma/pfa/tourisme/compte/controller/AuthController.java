package ma.pfa.tourisme.compte.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import ma.pfa.tourisme.compte.dto.AuthResponse;
import ma.pfa.tourisme.compte.dto.ConnexionRequest;
import ma.pfa.tourisme.compte.dto.InscriptionRequest;
import ma.pfa.tourisme.compte.service.AuthService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Routes publiques d'authentification. */
@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    @PostMapping("/inscription")
    @ResponseStatus(HttpStatus.CREATED)
    public AuthResponse inscription(@Valid @RequestBody InscriptionRequest requete) {
        return authService.sInscrire(requete);
    }

    @PostMapping("/connexion")
    public AuthResponse connexion(@Valid @RequestBody ConnexionRequest requete) {
        return authService.seConnecter(requete);
    }
}
