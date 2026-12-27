package ma.pfa.tourisme.avis.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import java.time.LocalDate;
import java.util.List;
import lombok.RequiredArgsConstructor;
import ma.pfa.tourisme.avis.dto.AvisAdminDto;
import ma.pfa.tourisme.avis.dto.AvisDto;
import ma.pfa.tourisme.avis.dto.AvisPublieDto;
import ma.pfa.tourisme.avis.dto.AvisRequest;
import ma.pfa.tourisme.avis.dto.LieuAvecAvisDto;
import ma.pfa.tourisme.avis.dto.ResumeAvisDto;
import ma.pfa.tourisme.avis.dto.StatistiquesAvisDto;
import ma.pfa.tourisme.avis.entity.Sentiment;
import ma.pfa.tourisme.avis.service.AvisAdminService;
import ma.pfa.tourisme.avis.service.AvisService;
import ma.pfa.tourisme.commun.config.OpenApiConfig;
import org.springframework.data.domain.Page;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Avis (M5) : consultation publique ; publication, modification et suppression par le Voyageur auteur. */
@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class AvisController {

    private final AvisService avisService;
    private final AvisAdminService avisAdminService;

    @Operation(summary = "Tous les avis de la plateforme, en lecture seule (EF-32)")
    @SecurityRequirement(name = OpenApiConfig.BEARER)
    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping("/admin/avis")
    public Page<AvisAdminDto> consulterAvis(@RequestParam(required = false) Sentiment sentiment,
                                            @RequestParam(defaultValue = "0") int page,
                                            @RequestParam(defaultValue = "20") int taille) {
        return avisAdminService.consulterAvis(sentiment, page, taille);
    }

    @Operation(summary = "Statistiques des sentiments, filtrables par lieu et période (EF-33)")
    @SecurityRequirement(name = OpenApiConfig.BEARER)
    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping("/admin/avis/statistiques")
    public StatistiquesAvisDto consulterStatistiquesAvis(
            @RequestParam(required = false) Long lieuId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate debut,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fin) {
        return avisAdminService.consulterStatistiquesAvis(lieuId, debut, fin);
    }

    @Operation(summary = "Lieux ayant reçu des avis, pour filtrer les statistiques (EF-33)")
    @SecurityRequirement(name = OpenApiConfig.BEARER)
    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping("/admin/avis/lieux")
    public List<LieuAvecAvisDto> lieuxAvecAvis() {
        return avisAdminService.lieuxAvecAvis();
    }

    @Operation(summary = "Avis d'un lieu ou d'un monument, du plus récent au plus ancien, filtrables par sentiment "
            + "(EF-28)")
    @GetMapping("/lieux/{lieuId}/avis")
    public Page<AvisDto> consulter(@PathVariable Long lieuId, @RequestParam(required = false) Sentiment sentiment,
                                   @RequestParam(defaultValue = "0") int page,
                                   @RequestParam(defaultValue = "10") int taille) {
        return avisService.consulter(lieuId, sentiment, page, taille);
    }

    @Operation(summary = "Note moyenne et nombre d'avis d'un lieu (EF-28)")
    @GetMapping("/lieux/{lieuId}/avis/resume")
    public ResumeAvisDto resumer(@PathVariable Long lieuId) {
        return avisService.resumer(lieuId);
    }

    @Operation(summary = "Mon avis sur un lieu ; 204 si je n'en ai pas publié")
    @SecurityRequirement(name = OpenApiConfig.BEARER)
    @PreAuthorize("hasRole('VOYAGEUR')")
    @GetMapping("/lieux/{lieuId}/avis/mien")
    public ResponseEntity<AvisDto> monAvis(Authentication authentification, @PathVariable Long lieuId) {
        return avisService.monAvis(authentification.getName(), lieuId)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.noContent().build());
    }

    @Operation(summary = "Publier un avis, analysé par l'IA ; un seul par voyageur et par lieu (EF-29)")
    @SecurityRequirement(name = OpenApiConfig.BEARER)
    @PreAuthorize("hasRole('VOYAGEUR')")
    @PostMapping("/lieux/{lieuId}/avis")
    @ResponseStatus(HttpStatus.CREATED)
    public AvisPublieDto publierAvis(Authentication authentification, @PathVariable Long lieuId,
                                     @Valid @RequestBody AvisRequest requete) {
        return avisService.publierAvis(authentification.getName(), lieuId, requete.texte(), requete.note());
    }

    @Operation(summary = "Modifier mon avis")
    @SecurityRequirement(name = OpenApiConfig.BEARER)
    @PreAuthorize("hasRole('VOYAGEUR')")
    @PutMapping("/avis/{id}")
    public AvisPublieDto modifier(Authentication authentification, @PathVariable Long id,
                                  @Valid @RequestBody AvisRequest requete) {
        return avisService.modifier(authentification.getName(), id, requete.texte(), requete.note());
    }

    @Operation(summary = "Supprimer mon avis (EF-30)")
    @SecurityRequirement(name = OpenApiConfig.BEARER)
    @PreAuthorize("hasRole('VOYAGEUR')")
    @DeleteMapping("/avis/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void supprimer(Authentication authentification, @PathVariable Long id) {
        avisService.supprimer(authentification.getName(), id);
    }
}
