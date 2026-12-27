package ma.pfa.tourisme.admin.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import lombok.RequiredArgsConstructor;
import ma.pfa.tourisme.admin.dto.PartenaireDto;
import ma.pfa.tourisme.admin.service.ActiviteAdminService;
import ma.pfa.tourisme.commun.config.OpenApiConfig;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Administration : Activités")
@RestController
@RequestMapping("/api/admin/partenaires")
@RequiredArgsConstructor
public class PartenaireAdminController {

    private final ActiviteAdminService activiteAdminService;

    @Operation(summary = "Partenaires auxquels rattacher une activité (EF-31)")
    @SecurityRequirement(name = OpenApiConfig.BEARER)
    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping
    public List<PartenaireDto> lister() {
        return activiteAdminService.partenaires();
    }
}
