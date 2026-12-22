package ma.pfa.tourisme.exploration.controller;

import io.swagger.v3.oas.annotations.Operation;
import java.util.List;
import lombok.RequiredArgsConstructor;
import ma.pfa.tourisme.exploration.dto.FicheMonumentDto;
import ma.pfa.tourisme.exploration.dto.MonumentProcheDto;
import ma.pfa.tourisme.exploration.service.MonumentService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Recherche manuelle d'un monument et fiche culturelle (EF-27) : consultation publique. */
@RestController
@RequestMapping("/api/monuments")
@RequiredArgsConstructor
public class MonumentController {

    private final MonumentService monumentService;

    @Operation(summary = "Monuments à moins de 1 km d'une position (sinon ceux de la ville la plus proche), "
            + "ou tous ceux d'une ville (EF-27)")
    @GetMapping
    public List<MonumentProcheDto> proches(@RequestParam(required = false) Double latitude,
                                           @RequestParam(required = false) Double longitude,
                                           @RequestParam(required = false) Long villeId) {
        return monumentService.versDtos(monumentService.rechercherMonumentsProches(latitude, longitude, villeId));
    }

    @Operation(summary = "Fiche culturelle d'un monument (EF-27)")
    @GetMapping("/{id}")
    public FicheMonumentDto fiche(@PathVariable Long id) {
        return monumentService.getFicheMonument(id);
    }
}
