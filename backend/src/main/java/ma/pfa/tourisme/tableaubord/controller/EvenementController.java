package ma.pfa.tourisme.tableaubord.controller;

import io.swagger.v3.oas.annotations.Operation;
import lombok.RequiredArgsConstructor;
import ma.pfa.tourisme.tableaubord.dto.EvenementDto;
import ma.pfa.tourisme.tableaubord.dto.EvenementResumeDto;
import ma.pfa.tourisme.tableaubord.service.EvenementService;
import org.springframework.data.web.PagedModel;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/evenements")
@RequiredArgsConstructor
public class EvenementController {

    private final EvenementService evenementService;

    @Operation(summary = "Actualités culturelles : événements en cours ou à venir (EF-11)")
    @GetMapping
    public PagedModel<EvenementResumeDto> lister(@RequestParam(required = false) Long villeId,
                                                 @RequestParam(defaultValue = "0") int page,
                                                 @RequestParam(defaultValue = "10") int taille) {
        return new PagedModel<>(evenementService.listerAVenir(villeId, page, taille));
    }

    @Operation(summary = "Détail d'un événement culturel (EF-11)")
    @GetMapping("/{id}")
    public EvenementDto consulter(@PathVariable Long id) {
        return evenementService.consulter(id);
    }
}
