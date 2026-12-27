package ma.pfa.tourisme.admin.service;

import ma.pfa.tourisme.admin.dto.EvenementAdminDto;
import ma.pfa.tourisme.admin.dto.EvenementAdminRequest;
import ma.pfa.tourisme.commun.erreur.RequeteInvalideException;
import ma.pfa.tourisme.exploration.entity.EvenementCulturel;
import ma.pfa.tourisme.exploration.repository.EvenementCulturelRepository;
import ma.pfa.tourisme.exploration.repository.VilleRepository;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

@Service
public class EvenementAdminService
        extends GestionContenu<EvenementCulturel, EvenementAdminRequest, EvenementAdminDto> {

    public EvenementAdminService(EvenementCulturelRepository repository, VilleRepository villeRepository) {
        super(repository, villeRepository, "titre", Sort.by(Sort.Direction.DESC, "dateDebut", "id"),
                "Événement introuvable.");
    }

    @Override
    protected EvenementCulturel nouveau() {
        return new EvenementCulturel();
    }

    @Override
    protected void appliquer(EvenementCulturel e, EvenementAdminRequest r) {
        if (r.dateFin() != null && r.dateFin().isBefore(r.dateDebut())) {
            throw new RequeteInvalideException("La date de fin doit suivre la date de début.");
        }
        e.setTitre(r.titre());
        e.setDescription(r.description());
        e.setDateDebut(r.dateDebut());
        e.setDateFin(r.dateFin());
        e.setVille(ville(r.villeId()));
    }

    @Override
    protected EvenementAdminDto dto(EvenementCulturel evenement) {
        return EvenementAdminDto.depuis(evenement);
    }
}
