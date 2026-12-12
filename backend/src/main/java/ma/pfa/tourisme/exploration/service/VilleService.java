package ma.pfa.tourisme.exploration.service;

import java.util.List;
import lombok.RequiredArgsConstructor;
import ma.pfa.tourisme.exploration.dto.VilleDto;
import ma.pfa.tourisme.exploration.repository.VilleRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class VilleService {

    private final VilleRepository villeRepository;

    public List<VilleDto> lister() {
        return villeRepository.findAllByOrderByNomAsc().stream()
                .map(v -> new VilleDto(v.getId(), v.getNom(), v.getRegion()))
                .toList();
    }
}
