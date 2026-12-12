package ma.pfa.tourisme.exploration.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import java.util.List;
import lombok.RequiredArgsConstructor;
import ma.pfa.tourisme.commun.config.OpenApiConfig;
import ma.pfa.tourisme.exploration.dto.FavoriDto;
import ma.pfa.tourisme.exploration.service.FavoriService;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Favoris (EF-24) : Voyageur connecté, sur ses propres favoris uniquement. */
@RestController
@RequestMapping("/api/favoris")
@RequiredArgsConstructor
@PreAuthorize("hasRole('VOYAGEUR')")
@SecurityRequirement(name = OpenApiConfig.BEARER)
public class FavoriController {

    private final FavoriService favoriService;

    @Operation(summary = "Mes lieux favoris, avec leurs coordonnées pour la carte (EF-24)")
    @GetMapping
    public List<FavoriDto> mesFavoris(Authentication authentification) {
        return favoriService.mesFavoris(authentification.getName());
    }

    @Operation(summary = "Ajouter un lieu à mes favoris ; sans effet s'il y est déjà (EF-24)")
    @PutMapping("/{lieuId}")
    public FavoriDto ajouter(Authentication authentification, @PathVariable Long lieuId) {
        return favoriService.ajouter(authentification.getName(), lieuId);
    }

    @Operation(summary = "Retirer un lieu de mes favoris ; sans effet s'il n'y est pas (EF-24)")
    @DeleteMapping("/{lieuId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void retirer(Authentication authentification, @PathVariable Long lieuId) {
        favoriService.retirer(authentification.getName(), lieuId);
    }
}
