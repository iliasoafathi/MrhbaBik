package ma.pfa.tourisme.planning.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import ma.pfa.tourisme.commun.config.OpenApiConfig;
import ma.pfa.tourisme.planning.dto.CriteresVoyageRequest;
import ma.pfa.tourisme.planning.dto.PartageDto;
import ma.pfa.tourisme.planning.dto.VoyageGenereDto;
import ma.pfa.tourisme.planning.dto.VoyageResumeDto;
import ma.pfa.tourisme.planning.dto.VoyageSauvegardeDto;
import ma.pfa.tourisme.planning.service.PlanningService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * Planification de voyage (M2). Génération et consultation d'un lien partagé : publiques.
 * Sauvegarde et gestion de ses voyages : Voyageur connecté, sur ses propres voyages uniquement.
 */
@RestController
@RequestMapping("/api/voyages")
@RequiredArgsConstructor
public class PlanningController {

    private final PlanningService planningService;

    @Operation(summary = "Générer un itinéraire jour par jour, avec budget et plats de la région (EF-12 à EF-17)")
    @PostMapping("/generer")
    public VoyageGenereDto generer(@Valid @RequestBody CriteresVoyageRequest criteres) {
        return planningService.generer(criteres);
    }

    @Operation(summary = "Sauvegarder un voyage : il est régénéré à partir des critères (EF-18)")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('VOYAGEUR')")
    @SecurityRequirement(name = OpenApiConfig.BEARER)
    public VoyageSauvegardeDto sauvegarder(Authentication authentification,
                                           @Valid @RequestBody CriteresVoyageRequest criteres) {
        return planningService.sauvegarder(authentification.getName(), criteres);
    }

    @Operation(summary = "Lister mes voyages sauvegardés, du plus récent au plus ancien (EF-19)")
    @GetMapping
    @PreAuthorize("hasRole('VOYAGEUR')")
    @SecurityRequirement(name = OpenApiConfig.BEARER)
    public Page<VoyageResumeDto> mesVoyages(Authentication authentification,
            @PageableDefault(size = 20, sort = "dateCreation", direction = Sort.Direction.DESC) Pageable pageable) {
        return planningService.mesVoyages(authentification.getName(), pageable);
    }

    @Operation(summary = "Consulter un de mes voyages : tout le programme en une réponse (EF-19)")
    @GetMapping("/{id}")
    @PreAuthorize("hasRole('VOYAGEUR')")
    @SecurityRequirement(name = OpenApiConfig.BEARER)
    public VoyageSauvegardeDto consulter(Authentication authentification, @PathVariable Long id) {
        return planningService.consulter(authentification.getName(), id);
    }

    @Operation(summary = "Partager un de mes voyages par un lien public en lecture seule (EF-19)")
    @PostMapping("/{id}/partage")
    @PreAuthorize("hasRole('VOYAGEUR')")
    @SecurityRequirement(name = OpenApiConfig.BEARER)
    public PartageDto partager(Authentication authentification, @PathVariable Long id) {
        return planningService.partager(authentification.getName(), id);
    }

    @Operation(summary = "Supprimer un de mes voyages (EF-19)")
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasRole('VOYAGEUR')")
    @SecurityRequirement(name = OpenApiConfig.BEARER)
    public void supprimer(Authentication authentification, @PathVariable Long id) {
        planningService.supprimer(authentification.getName(), id);
    }

    @Operation(summary = "Consulter un voyage partagé, sans connexion et en lecture seule (EF-19)")
    @GetMapping("/partages/{lienPartage}")
    public VoyageGenereDto consulterPartage(@PathVariable String lienPartage) {
        return planningService.consulterPartage(lienPartage);
    }
}
