package ma.pfa.tourisme.compte.controller;

import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import ma.pfa.tourisme.commun.config.OpenApiConfig;
import ma.pfa.tourisme.compte.dto.ModificationProfilRequest;
import ma.pfa.tourisme.compte.dto.ProfilDto;
import ma.pfa.tourisme.compte.service.ProfilService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Profil de l'utilisateur connecté (voyageur ou administrateur). */
@RestController
@RequestMapping("/api/profil")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('VOYAGEUR', 'ADMIN')")
@SecurityRequirement(name = OpenApiConfig.BEARER)
public class ProfilController {

    private final ProfilService profilService;

    @GetMapping
    public ProfilDto consulter(Authentication authentification) {
        return profilService.consulterProfil(authentification.getName());
    }

    @PutMapping
    public ProfilDto modifier(Authentication authentification, @Valid @RequestBody ModificationProfilRequest requete) {
        return profilService.modifierProfil(authentification.getName(), requete);
    }
}
