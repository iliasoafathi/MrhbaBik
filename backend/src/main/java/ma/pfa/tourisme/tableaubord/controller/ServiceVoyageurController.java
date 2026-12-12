package ma.pfa.tourisme.tableaubord.controller;

import io.swagger.v3.oas.annotations.Operation;
import java.util.List;
import lombok.RequiredArgsConstructor;
import ma.pfa.tourisme.exploration.entity.TypeService;
import ma.pfa.tourisme.tableaubord.dto.ServiceVoyageurDto;
import ma.pfa.tourisme.tableaubord.service.ServiceVoyageurService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/services-voyageurs")
@RequiredArgsConstructor
public class ServiceVoyageurController {

    private final ServiceVoyageurService serviceVoyageurService;

    @Operation(summary = "Services voyageurs et lien vers le partenaire (EF-09)")
    @GetMapping
    public List<ServiceVoyageurDto> lister(@RequestParam(required = false) TypeService type) {
        return serviceVoyageurService.lister(type);
    }
}
