package ma.pfa.tourisme.admin.controller;

import io.swagger.v3.oas.annotations.tags.Tag;
import ma.pfa.tourisme.admin.dto.LieuAdminDto;
import ma.pfa.tourisme.admin.dto.LieuAdminRequest;
import ma.pfa.tourisme.admin.service.LieuAdminService;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Administration : Lieux")
@RestController
@RequestMapping("/api/admin/lieux")
public class LieuAdminController extends GestionContenuController<LieuAdminRequest, LieuAdminDto> {

    public LieuAdminController(LieuAdminService service) {
        super(service);
    }
}
