package ma.pfa.tourisme.admin.controller;

import io.swagger.v3.oas.annotations.tags.Tag;
import ma.pfa.tourisme.admin.dto.MonumentAdminDto;
import ma.pfa.tourisme.admin.dto.MonumentAdminRequest;
import ma.pfa.tourisme.admin.service.MonumentAdminService;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Administration : Monuments")
@RestController
@RequestMapping("/api/admin/monuments")
public class MonumentAdminController extends GestionContenuController<MonumentAdminRequest, MonumentAdminDto> {

    public MonumentAdminController(MonumentAdminService service) {
        super(service);
    }
}
