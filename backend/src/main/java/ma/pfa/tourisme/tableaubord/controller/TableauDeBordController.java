package ma.pfa.tourisme.tableaubord.controller;

import io.swagger.v3.oas.annotations.Operation;
import lombok.RequiredArgsConstructor;
import ma.pfa.tourisme.tableaubord.dto.TableauDeBordDto;
import ma.pfa.tourisme.tableaubord.service.TableauDeBordService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Tableau de bord (M1), public : visiteurs et voyageurs. */
@RestController
@RequestMapping("/api/tableau-de-bord")
@RequiredArgsConstructor
public class TableauDeBordController {

    private final TableauDeBordService tableauDeBordService;

    @Operation(summary = "Accueil contextualisé : ville la plus proche, météo et suggestions (EF-06 à EF-08)")
    @GetMapping
    public TableauDeBordDto consulter(@RequestParam(name = "lat", required = false) Double latitude,
                                      @RequestParam(name = "lon", required = false) Double longitude) {
        return tableauDeBordService.consulter(latitude, longitude);
    }
}
