package ma.pfa.tourisme.admin.controller;

import io.swagger.v3.oas.annotations.tags.Tag;
import ma.pfa.tourisme.admin.dto.NumeroUrgenceAdminDto;
import ma.pfa.tourisme.admin.dto.NumeroUrgenceAdminRequest;
import ma.pfa.tourisme.admin.service.NumeroUrgenceAdminService;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Administration : Numéros d'urgence")
@RestController
@RequestMapping("/api/admin/numeros-urgence")
public class NumeroUrgenceAdminController extends GestionContenuController<NumeroUrgenceAdminRequest, NumeroUrgenceAdminDto> {

    public NumeroUrgenceAdminController(NumeroUrgenceAdminService service) {
        super(service);
    }
}
