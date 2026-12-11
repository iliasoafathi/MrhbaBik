package ma.pfa.tourisme.planning.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import ma.pfa.tourisme.exploration.entity.Lieu;

@Entity
@Table(name = "activite_programmee")
@Getter
@Setter
@NoArgsConstructor
public class ActiviteProgrammee {

    /** Identifiant technique (absent du diagramme, requis par JPA). */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private int ordre;

    @Column(length = 50)
    private String creneau;

    @Column(columnDefinition = "text")
    private String description;

    @Column(name = "cout_estime", nullable = false)
    private double coutEstime;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "jour_id", nullable = false)
    private JourItineraire jour;

    /** Lieu concerné, facultatif. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "lieu_id")
    private Lieu lieu;
}
