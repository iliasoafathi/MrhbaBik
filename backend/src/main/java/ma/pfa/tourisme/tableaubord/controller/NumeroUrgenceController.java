package ma.pfa.tourisme.tableaubord.controller;

import io.swagger.v3.oas.annotations.Operation;
import java.util.List;
import lombok.RequiredArgsConstructor;
import ma.pfa.tourisme.tableaubord.dto.NumeroUrgenceDto;
import ma.pfa.tourisme.tableaubord.service.NumeroUrgenceService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/numeros-urgence")
@RequiredArgsConstructor
public class NumeroUrgenceController {

    private final NumeroUrgenceService numeroUrgenceService;

    @Operation(summary = "Numéros d'urgence nationaux et de la ville (EF-10)")
    @GetMapping
    public List<NumeroUrgenceDto> lister(@RequestParam(required = false) Long villeId) {
        return numeroUrgenceService.lister(villeId);
    }
}
