package ma.pfa.tourisme.admin.service;

import ma.pfa.tourisme.admin.dto.PlatAdminDto;
import ma.pfa.tourisme.admin.dto.PlatAdminRequest;
import ma.pfa.tourisme.exploration.entity.Plat;
import ma.pfa.tourisme.exploration.repository.PlatRepository;
import ma.pfa.tourisme.exploration.repository.VilleRepository;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

@Service
public class PlatAdminService extends GestionContenu<Plat, PlatAdminRequest, PlatAdminDto> {

    public PlatAdminService(PlatRepository repository, VilleRepository villeRepository) {
        super(repository, villeRepository, "nom", Sort.by("nom", "id"), "Plat introuvable.");
    }

    @Override
    protected Plat nouveau() {
        return new Plat();
    }

    @Override
    protected void appliquer(Plat p, PlatAdminRequest r) {
        p.setNom(r.nom());
        p.setDescription(r.description());
        p.setImageUrl(r.imageUrl());
        p.setVille(ville(r.villeId()));
    }

    @Override
    protected PlatAdminDto dto(Plat plat) {
        return PlatAdminDto.depuis(plat);
    }
}
