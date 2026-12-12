package ma.pfa.tourisme.tableaubord.service;

import java.util.List;
import lombok.RequiredArgsConstructor;
import ma.pfa.tourisme.exploration.entity.ServiceVoyageur;
import ma.pfa.tourisme.exploration.entity.TypeService;
import ma.pfa.tourisme.exploration.repository.ServiceVoyageurRepository;
import ma.pfa.tourisme.tableaubord.dto.ServiceVoyageurDto;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Services voyageurs (EF-09) : simples liens vers les partenaires, aucun paiement. */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ServiceVoyageurService {

    private static final Sort TRI = Sort.by("type", "nom");

    private final ServiceVoyageurRepository serviceVoyageurRepository;

    /** {@code type} null : tous les services. */
    public List<ServiceVoyageurDto> lister(TypeService type) {
        List<ServiceVoyageur> services = type == null
                ? serviceVoyageurRepository.findAllBy(TRI)
                : serviceVoyageurRepository.findByType(type, TRI);
        return services.stream()
                .map(s -> new ServiceVoyageurDto(s.getId(), s.getNom(), s.getType(), s.getLienExterne(),
                        s.getPartenaire().getNom()))
                .toList();
    }
}
