package ma.pfa.tourisme.exploration.controller;

import io.swagger.v3.oas.annotations.Operation;
import java.util.List;
import lombok.RequiredArgsConstructor;
import ma.pfa.tourisme.exploration.dto.VilleDto;
import ma.pfa.tourisme.exploration.service.VilleService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/villes")
@RequiredArgsConstructor
public class VilleController {

    private final VilleService villeService;

    @Operation(summary = "Villes disponibles (destination et étapes d'un voyage)")
    @GetMapping
    public List<VilleDto> lister() {
        return villeService.lister();
    }
}
