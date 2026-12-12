package ma.pfa.tourisme.planning.controller;

import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import ma.pfa.tourisme.planning.dto.CriteresVoyageRequest;
import ma.pfa.tourisme.planning.dto.VoyageGenereDto;
import ma.pfa.tourisme.planning.service.PlanningService;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Planification de voyage (M2). La génération est publique ; la sauvegarde (EF-18) viendra plus tard. */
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
}
