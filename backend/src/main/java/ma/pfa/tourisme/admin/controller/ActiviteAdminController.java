package ma.pfa.tourisme.admin.controller;

import io.swagger.v3.oas.annotations.tags.Tag;
import ma.pfa.tourisme.admin.dto.ActiviteAdminDto;
import ma.pfa.tourisme.admin.dto.ActiviteAdminRequest;
import ma.pfa.tourisme.admin.service.ActiviteAdminService;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Administration : Activités")
@RestController
@RequestMapping("/api/admin/activites")
public class ActiviteAdminController extends GestionContenuController<ActiviteAdminRequest, ActiviteAdminDto> {

    public ActiviteAdminController(ActiviteAdminService service) {
        super(service);
    }
}
