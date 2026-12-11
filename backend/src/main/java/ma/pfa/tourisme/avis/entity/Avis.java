package ma.pfa.tourisme.avis.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import ma.pfa.tourisme.compte.entity.Voyageur;
import ma.pfa.tourisme.exploration.entity.Lieu;

@Entity
@Table(name = "avis")
@Getter
@Setter
@NoArgsConstructor
public class Avis {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, columnDefinition = "text")
    private String texte;

    /** Entre 1 et 5. */
    @Column(nullable = false)
    private int note;

    @Column(nullable = false)
    private LocalDateTime date;

    /** Renseigné par service-ia (/sentiment) à la publication ; null si l'analyse a échoué. */
    @Enumerated(EnumType.STRING)
    @Column(length = 10)
    private Sentiment sentiment;

    @Column(name = "score_sentiment")
    private Double scoreSentiment;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "voyageur_id", nullable = false)
    private Voyageur voyageur;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "lieu_id", nullable = false)
    private Lieu lieu;
}
