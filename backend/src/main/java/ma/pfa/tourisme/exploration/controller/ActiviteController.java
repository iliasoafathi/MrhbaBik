package ma.pfa.tourisme.exploration.controller;

import io.swagger.v3.oas.annotations.Operation;
import lombok.RequiredArgsConstructor;
import ma.pfa.tourisme.exploration.dto.ActiviteDto;
import ma.pfa.tourisme.exploration.dto.ActiviteResumeDto;
import ma.pfa.tourisme.exploration.entity.TypeActivite;
import ma.pfa.tourisme.exploration.service.ActiviteService;
import org.springframework.data.domain.Page;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Catalogue d'activités (M3) : consultation publique ; la réservation se fait chez le partenaire. */
@RestController
@RequestMapping("/api/activites")
@RequiredArgsConstructor
public class ActiviteController {

    private final ActiviteService activiteService;

    @Operation(summary = "Rechercher dans le catalogue d'activités : ville, type, prix maximum, texte (EF-22)")
    @GetMapping
    public Page<ActiviteResumeDto> rechercher(@RequestParam(required = false) Long villeId,
                                              @RequestParam(required = false) TypeActivite type,
                                              @RequestParam(required = false) Double prixMax,
                                              @RequestParam(required = false) String recherche,
                                              @RequestParam(defaultValue = "0") int page,
                                              @RequestParam(defaultValue = "20") int taille) {
        return activiteService.rechercher(villeId, type, prixMax, recherche, page, taille);
    }

    @Operation(summary = "Détail d'une activité avec le lien de réservation du partenaire (EF-22, EF-23)")
    @GetMapping("/{id}")
    public ActiviteDto consulter(@PathVariable Long id) {
        return activiteService.consulter(id);
    }
}
