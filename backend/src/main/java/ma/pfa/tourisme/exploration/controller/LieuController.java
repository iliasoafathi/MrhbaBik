package ma.pfa.tourisme.exploration.controller;

import io.swagger.v3.oas.annotations.Operation;
import lombok.RequiredArgsConstructor;
import ma.pfa.tourisme.exploration.dto.LieuDetailDto;
import ma.pfa.tourisme.exploration.dto.LieuProximiteDto;
import ma.pfa.tourisme.exploration.service.LieuService;
import org.springframework.data.domain.Page;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Exploration locale (M3) : consultation publique des lieux. */
@RestController
@RequestMapping("/api/lieux")
@RequiredArgsConstructor
public class LieuController {

    private final LieuService lieuService;

    @Operation(summary = "Lieux à proximité d'une position GPS (ou du centre d'une ville), avec distance et statut "
            + "d'ouverture, filtrables par catégorie ou MONUMENT (EF-20, EF-21)")
    @GetMapping("/proximite")
    public Page<LieuProximiteDto> aProximite(@RequestParam(required = false) Double latitude,
                                             @RequestParam(required = false) Double longitude,
                                             @RequestParam(required = false) Long villeId,
                                             @RequestParam(defaultValue = "2000") int rayon,
                                             @RequestParam(required = false) String categorie,
                                             @RequestParam(defaultValue = "0") int page,
                                             @RequestParam(defaultValue = "20") int taille) {
        return lieuService.aProximite(latitude, longitude, villeId, rayon, categorie, page, taille);
    }

    @Operation(summary = "Détail d'un lieu, avec son statut d'ouverture")
    @GetMapping("/{id}")
    public LieuDetailDto consulter(@PathVariable Long id) {
        return lieuService.consulter(id);
    }
}
