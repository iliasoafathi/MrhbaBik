package ma.pfa.tourisme.reconnaissance.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.LocalDateTime;
import java.util.List;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import ma.pfa.tourisme.compte.entity.Voyageur;
import ma.pfa.tourisme.exploration.entity.Monument;

@Entity
@Table(name = "reconnaissance_monument")
@Getter
@Setter
@NoArgsConstructor
public class ReconnaissanceMonument {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Toujours null dans le MVP : les photos ne sont pas conservées (vie privée). */
    @Column(name = "photo_url")
    private String photoUrl;

    @Column(nullable = false)
    private LocalDateTime date;

    /** Entre 0 et 1. */
    @Column(name = "score_confiance", nullable = false)
    private double scoreConfiance;

    private Double latitude;

    private Double longitude;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "voyageur_id", nullable = false)
    private Voyageur voyageur;

    /** Monument identifié ; null = non reconnu. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "monument_id")
    private Monument monument;

    /**
     * Associe le monument dont le code a été renvoyé par service-ia.
     *
     * @param codeMonument null si aucun monument n'est reconnu
     * @return le monument identifié, ou null
     */
    public Monument identifier(String codeMonument, List<Monument> candidats) {
        monument = candidats.stream()
                .filter(m -> m.getCodeApiVision().equals(codeMonument))
                .findFirst()
                .orElse(null);
        return monument;
    }
}
