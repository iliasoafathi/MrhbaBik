package ma.pfa.tourisme.tableaubord.service;

import java.util.List;
import lombok.RequiredArgsConstructor;
import ma.pfa.tourisme.exploration.entity.NumeroUrgence;
import ma.pfa.tourisme.exploration.repository.NumeroUrgenceRepository;
import ma.pfa.tourisme.tableaubord.dto.NumeroUrgenceDto;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Numéros d'urgence (EF-10) : nationaux, plus ceux de la ville demandée. */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class NumeroUrgenceService {

    private final NumeroUrgenceRepository numeroUrgenceRepository;

    /** {@code villeId} null : numéros nationaux uniquement. */
    public List<NumeroUrgenceDto> lister(Long villeId) {
        List<NumeroUrgence> numeros = villeId == null
                ? numeroUrgenceRepository.findByVilleIsNullOrderByIdAsc()
                : numeroUrgenceRepository.findByVilleIsNullOrVilleIdOrderByIdAsc(villeId);
        return numeros.stream()
                .map(n -> new NumeroUrgenceDto(n.getId(), n.getService(), n.getNumero(),
                        n.getVille() == null ? null : n.getVille().getNom()))
                .toList();
    }
}
