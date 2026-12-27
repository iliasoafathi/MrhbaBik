package ma.pfa.tourisme.admin.controller;

import io.swagger.v3.oas.annotations.tags.Tag;
import ma.pfa.tourisme.admin.dto.EvenementAdminDto;
import ma.pfa.tourisme.admin.dto.EvenementAdminRequest;
import ma.pfa.tourisme.admin.service.EvenementAdminService;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Administration : Événements culturels")
@RestController
@RequestMapping("/api/admin/evenements")
public class EvenementAdminController extends GestionContenuController<EvenementAdminRequest, EvenementAdminDto> {

    public EvenementAdminController(EvenementAdminService service) {
        super(service);
    }
}
