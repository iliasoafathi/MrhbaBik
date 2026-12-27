package ma.pfa.tourisme.admin.controller;

import io.swagger.v3.oas.annotations.tags.Tag;
import ma.pfa.tourisme.admin.dto.PlatAdminDto;
import ma.pfa.tourisme.admin.dto.PlatAdminRequest;
import ma.pfa.tourisme.admin.service.PlatAdminService;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Administration : Plats")
@RestController
@RequestMapping("/api/admin/plats")
public class PlatAdminController extends GestionContenuController<PlatAdminRequest, PlatAdminDto> {

    public PlatAdminController(PlatAdminService service) {
        super(service);
    }
}
