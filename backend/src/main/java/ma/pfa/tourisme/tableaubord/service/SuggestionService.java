package ma.pfa.tourisme.tableaubord.service;

import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import ma.pfa.tourisme.commun.externe.MeteoActuelle;
import ma.pfa.tourisme.exploration.entity.CategorieLieu;
import ma.pfa.tourisme.exploration.entity.Lieu;
import ma.pfa.tourisme.exploration.repository.LieuRepository;
import ma.pfa.tourisme.exploration.repository.MonumentRepository;
import ma.pfa.tourisme.tableaubord.dto.LieuSuggereDto;
import ma.pfa.tourisme.tableaubord.dto.SuggestionDto;
import org.springframework.data.domain.Limit;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Suggestions d'activités selon la météo (EF-08) : règles simples, puis quelques lieux de la ville. */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class SuggestionService {

    /** Au-delà : chaleur forte, activités à l'ombre. */
    static final double SEUIL_CHALEUR = 35;
    /** En deçà : temps frais. */
    static final double SEUIL_FRAIS = 10;
    private static final Limit LIEUX_PAR_SUGGESTION = Limit.of(3);

    private final LieuRepository lieuRepository;
    private final MonumentRepository monumentRepository;

    /** Type d'activité suggérée. {@code categorie} null : monuments (remparts, palais, médersas). */
    enum TypeSuggestion {
        JARDINS("Balade dans les jardins", "Profitez du beau temps à l'ombre des palmiers et des bassins.",
                "park", CategorieLieu.JARDIN),
        MONUMENTS("Remparts et monuments", "Portes, remparts, palais et médersas : le patrimoine de la ville.",
                "fort", null),
        TERRASSE("Pause en terrasse", "Un thé à la menthe avec vue, pour souffler entre deux visites.",
                "local_cafe", CategorieLieu.CAFE),
        MUSEES("Musées à l'abri", "Collections d'art et d'histoire, au sec et au frais.",
                "museum", CategorieLieu.MUSEE),
        DINER("Dîner traditionnel", "Tajines, couscous et pâtisseries pour finir la journée.",
                "restaurant", CategorieLieu.RESTAURANT);

        final String titre;
        final String description;
        final String icone;
        final CategorieLieu categorie;

        TypeSuggestion(String titre, String description, String icone, CategorieLieu categorie) {
            this.titre = titre;
            this.description = description;
            this.icone = icone;
            this.categorie = categorie;
        }
    }

    /** Règle retenue : la raison affichée et les types d'activités, du plus au moins pertinent. */
    record Regle(String raison, List<TypeSuggestion> types) {
    }

    static Regle choisirRegle(Optional<MeteoActuelle> meteo) {
        if (meteo.isEmpty()) {
            return new Regle("Nos incontournables, quel que soit le temps.",
                    List.of(TypeSuggestion.MONUMENTS, TypeSuggestion.MUSEES, TypeSuggestion.TERRASSE));
        }
        MeteoActuelle m = meteo.get();
        if (ConditionMeteo.depuisCode(m.codeMeteo()).intemperie()) {
            return new Regle("Temps humide : des visites à l'abri.",
                    List.of(TypeSuggestion.MUSEES, TypeSuggestion.MONUMENTS, TypeSuggestion.TERRASSE));
        }
        if (!m.estJour()) {
            return new Regle("La nuit tombe : place aux saveurs locales.",
                    List.of(TypeSuggestion.DINER, TypeSuggestion.TERRASSE));
        }
        if (m.temperature() >= SEUIL_CHALEUR) {
            return new Regle("Forte chaleur : restez au frais, les jardins en fin de journée.",
                    List.of(TypeSuggestion.MUSEES, TypeSuggestion.TERRASSE, TypeSuggestion.JARDINS));
        }
        if (m.temperature() < SEUIL_FRAIS) {
            return new Regle("Temps frais : alternez visites couvertes et balades courtes.",
                    List.of(TypeSuggestion.MUSEES, TypeSuggestion.MONUMENTS, TypeSuggestion.TERRASSE));
        }
        return new Regle("Temps idéal pour se promener.",
                List.of(TypeSuggestion.JARDINS, TypeSuggestion.MONUMENTS, TypeSuggestion.TERRASSE));
    }

    public List<SuggestionDto> suggerer(Regle regle, Long villeId) {
        return regle.types().stream()
                .map(t -> new SuggestionDto(t.name(), t.titre, t.description, t.icone, lieux(t, villeId)))
                .toList();
    }

    private List<LieuSuggereDto> lieux(TypeSuggestion type, Long villeId) {
        List<? extends Lieu> lieux = type.categorie == null
                ? monumentRepository.findByVilleIdOrderByNomAsc(villeId, LIEUX_PAR_SUGGESTION)
                : lieuRepository.findByVilleIdAndCategorieOrderByNomAsc(villeId, type.categorie, LIEUX_PAR_SUGGESTION);
        return lieux.stream()
                .map(l -> new LieuSuggereDto(l.getId(), l.getNom(), l.getAdresse(), l.getHoraires()))
                .toList();
    }
}
