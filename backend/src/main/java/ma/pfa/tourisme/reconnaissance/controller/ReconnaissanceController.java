package ma.pfa.tourisme.reconnaissance.controller;

import io.swagger.v3.oas.annotations.Operation;
import java.io.IOException;
import java.security.Principal;
import lombok.RequiredArgsConstructor;
import ma.pfa.tourisme.reconnaissance.dto.ReconnaissanceDto;
import ma.pfa.tourisme.reconnaissance.service.ReconnaissanceService;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

/** Reconnaissance d'un monument (M4) : ouverte au visiteur, historisée pour le voyageur connecté. */
@RestController
@RequestMapping("/api/reconnaissances")
@RequiredArgsConstructor
public class ReconnaissanceController {

    private final ReconnaissanceService reconnaissanceService;

    @Operation(summary = "Reconnaître un monument à partir d'une photo (JPEG, PNG ou WebP, 5 Mo au plus) et d'une "
            + "position GPS, ou d'une ville à défaut (EF-25 à EF-27)")
    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ReconnaissanceDto reconnaitre(@RequestPart MultipartFile image,
                                         @RequestParam(required = false) Double latitude,
                                         @RequestParam(required = false) Double longitude,
                                         @RequestParam(required = false) Long villeId,
                                         Principal compte) throws IOException {
        return reconnaissanceService.reconnaitre(image.getBytes(), latitude, longitude, villeId,
                compte == null ? null : compte.getName());
    }
}
