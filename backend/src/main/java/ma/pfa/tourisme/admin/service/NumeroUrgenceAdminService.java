package ma.pfa.tourisme.admin.service;

import ma.pfa.tourisme.admin.dto.NumeroUrgenceAdminDto;
import ma.pfa.tourisme.admin.dto.NumeroUrgenceAdminRequest;
import ma.pfa.tourisme.exploration.entity.NumeroUrgence;
import ma.pfa.tourisme.exploration.repository.NumeroUrgenceRepository;
import ma.pfa.tourisme.exploration.repository.VilleRepository;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

@Service
public class NumeroUrgenceAdminService
        extends GestionContenu<NumeroUrgence, NumeroUrgenceAdminRequest, NumeroUrgenceAdminDto> {

    public NumeroUrgenceAdminService(NumeroUrgenceRepository repository, VilleRepository villeRepository) {
        super(repository, villeRepository, "service", Sort.by("service", "id"), "Numéro d'urgence introuvable.");
    }

    @Override
    protected NumeroUrgence nouveau() {
        return new NumeroUrgence();
    }

    @Override
    protected void appliquer(NumeroUrgence n, NumeroUrgenceAdminRequest r) {
        n.setService(r.service());
        n.setNumero(r.numero());
        n.setVille(ville(r.villeId()));
    }

    @Override
    protected NumeroUrgenceAdminDto dto(NumeroUrgence numero) {
        return NumeroUrgenceAdminDto.depuis(numero);
    }
}
