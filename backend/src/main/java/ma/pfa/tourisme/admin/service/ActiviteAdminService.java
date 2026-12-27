package ma.pfa.tourisme.admin.service;

import java.util.List;
import ma.pfa.tourisme.admin.dto.ActiviteAdminDto;
import ma.pfa.tourisme.admin.dto.ActiviteAdminRequest;
import ma.pfa.tourisme.admin.dto.PartenaireDto;
import ma.pfa.tourisme.commun.erreur.RequeteInvalideException;
import ma.pfa.tourisme.exploration.entity.Activite;
import ma.pfa.tourisme.exploration.repository.ActiviteRepository;
import ma.pfa.tourisme.exploration.repository.PartenaireRepository;
import ma.pfa.tourisme.exploration.repository.VilleRepository;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ActiviteAdminService extends GestionContenu<Activite, ActiviteAdminRequest, ActiviteAdminDto> {

    private final PartenaireRepository partenaireRepository;

    public ActiviteAdminService(ActiviteRepository repository, VilleRepository villeRepository,
                                PartenaireRepository partenaireRepository) {
        super(repository, villeRepository, "titre", Sort.by("titre", "id"), "Activité introuvable.");
        this.partenaireRepository = partenaireRepository;
    }

    @Transactional(readOnly = true)
    public List<PartenaireDto> partenaires() {
        return partenaireRepository.findAll(Sort.by("nom", "id")).stream().map(PartenaireDto::depuis).toList();
    }

    @Override
    protected Activite nouveau() {
        return new Activite();
    }

    @Override
    protected void appliquer(Activite a, ActiviteAdminRequest r) {
        a.setTitre(r.titre());
        a.setType(r.type());
        a.setDescription(r.description());
        a.setPrix(r.prix());
        a.setDevise(r.devise());
        a.setLienReservation(r.lienReservation());
        a.setVille(ville(r.villeId()));
        a.setPartenaire(partenaireRepository.findById(r.partenaireId())
                .orElseThrow(() -> new RequeteInvalideException("Partenaire inconnu.")));
    }

    @Override
    protected ActiviteAdminDto dto(Activite activite) {
        return ActiviteAdminDto.depuis(activite);
    }
}
