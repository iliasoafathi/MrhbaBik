package ma.pfa.tourisme.admin.service;

import java.util.List;
import ma.pfa.tourisme.admin.dto.LieuAdminDto;
import ma.pfa.tourisme.admin.dto.LieuAdminRequest;
import ma.pfa.tourisme.avis.repository.AvisRepository;
import ma.pfa.tourisme.exploration.entity.Lieu;
import ma.pfa.tourisme.exploration.entity.Monument;
import ma.pfa.tourisme.exploration.repository.LieuRepository;
import ma.pfa.tourisme.exploration.repository.VilleRepository;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;

/** Lieux hors monuments, gérés à part par {@link MonumentAdminService}. */
@Service
public class LieuAdminService extends GestionContenu<Lieu, LieuAdminRequest, LieuAdminDto> {

    private final AvisRepository avisRepository;

    public LieuAdminService(LieuRepository repository, VilleRepository villeRepository,
                            AvisRepository avisRepository) {
        super(repository, villeRepository, "nom", Sort.by("nom", "id"), "Lieu introuvable.");
        this.avisRepository = avisRepository;
    }

    @Override
    protected List<Specification<Lieu>> perimetre() {
        return List.of((l, q, cb) -> cb.equal(l.type(), Lieu.class));
    }

    @Override
    protected boolean gere(Lieu lieu) {
        return !(lieu instanceof Monument);
    }

    @Override
    protected Lieu nouveau() {
        return new Lieu();
    }

    @Override
    protected void appliquer(Lieu l, LieuAdminRequest r) {
        l.setNom(r.nom());
        l.setCategorie(r.categorie());
        l.setAdresse(r.adresse());
        l.setLatitude(r.latitude());
        l.setLongitude(r.longitude());
        l.setHoraires(r.horaires());
        l.setVille(ville(r.villeId()));
    }

    @Override
    protected void avantSuppression(Lieu lieu) {
        if (avisRepository.existsByLieuId(lieu.getId())) {
            throw ConflitContenuException.lieuAvecAvis();
        }
    }

    @Override
    protected ConflitContenuException conflitSuppression() {
        return ConflitContenuException.lieuAvecAvis();
    }

    @Override
    protected LieuAdminDto dto(Lieu lieu) {
        return LieuAdminDto.depuis(lieu);
    }
}
