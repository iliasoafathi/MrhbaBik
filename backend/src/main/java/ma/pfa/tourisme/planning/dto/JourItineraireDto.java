package ma.pfa.tourisme.planning.dto;

import java.util.List;
import ma.pfa.tourisme.exploration.dto.VilleDto;

public record JourItineraireDto(int numeroJour, String titre, VilleDto ville, double coutJour,
                                List<ActiviteProgrammeeDto> activites) {
}
