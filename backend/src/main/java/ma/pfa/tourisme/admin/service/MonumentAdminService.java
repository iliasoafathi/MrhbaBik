package ma.pfa.tourisme.admin.service;

import ma.pfa.tourisme.admin.dto.MonumentAdminDto;
import ma.pfa.tourisme.admin.dto.MonumentAdminRequest;
import ma.pfa.tourisme.avis.repository.AvisRepository;
import ma.pfa.tourisme.exploration.entity.Monument;
import ma.pfa.tourisme.exploration.repository.MonumentRepository;
import ma.pfa.tourisme.exploration.repository.VilleRepository;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

@Service
public class MonumentAdminService extends GestionContenu<Monument, MonumentAdminRequest, MonumentAdminDto> {

    private final MonumentRepository repository;
    private final AvisRepository avisRepository;

    public MonumentAdminService(MonumentRepository repository, VilleRepository villeRepository,
                                AvisRepository avisRepository) {
        super(repository, villeRepository, "nom", Sort.by("nom", "id"), "Monument introuvable.");
        this.repository = repository;
        this.avisRepository = avisRepository;
    }

    @Override
    protected Monument nouveau() {
        return new Monument();
    }

    @Override
    protected void appliquer(Monument m, MonumentAdminRequest r) {
        repository.findByCodeApiVision(r.codeApiVision())
                .filter(autre -> !autre.getId().equals(m.getId()))
                .ifPresent(autre -> {
                    throw ConflitContenuException.codeDejaUtilise();
                });
        m.setNom(r.nom());
        m.setAdresse(r.adresse());
        m.setLatitude(r.latitude());
        m.setLongitude(r.longitude());
        m.setHoraires(r.horaires());
        m.setVille(ville(r.villeId()));
        m.setHistoire(r.histoire());
        m.setEpoque(r.epoque());
        m.setStyleArchitectural(r.styleArchitectural());
        m.setCodeApiVision(r.codeApiVision());
        m.setNomAnglais(r.nomAnglais());
    }

    @Override
    protected void avantSuppression(Monument monument) {
        if (avisRepository.existsByLieuId(monument.getId())) {
            throw ConflitContenuException.lieuAvecAvis();
        }
    }

    @Override
    protected ConflitContenuException conflitEnregistrement() {
        return ConflitContenuException.codeDejaUtilise();
    }

    @Override
    protected ConflitContenuException conflitSuppression() {
        return ConflitContenuException.lieuAvecAvis();
    }

    @Override
    protected MonumentAdminDto dto(Monument monument) {
        return MonumentAdminDto.depuis(monument);
    }
}
