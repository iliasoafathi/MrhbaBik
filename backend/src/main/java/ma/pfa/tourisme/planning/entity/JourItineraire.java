package ma.pfa.tourisme.planning.entity;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.util.ArrayList;
import java.util.List;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import ma.pfa.tourisme.exploration.entity.Ville;

@Entity
@Table(name = "jour_itineraire", uniqueConstraints = @UniqueConstraint(
        name = "uk_jour_itineraire_voyage_numero", columnNames = {"voyage_id", "numero_jour"}))
@Getter
@Setter
@NoArgsConstructor
public class JourItineraire {

    /** Identifiant technique (absent du diagramme, requis par JPA). */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "numero_jour", nullable = false)
    private int numeroJour;

    @Column(length = 150)
    private String titre;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "voyage_id", nullable = false)
    private Voyage voyage;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "ville_id", nullable = false)
    private Ville ville;

    @OneToMany(mappedBy = "jour", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("ordre ASC")
    private List<ActiviteProgrammee> activites = new ArrayList<>();

    /** Somme des coûts estimés des activités du jour. */
    public double calculerCoutJour() {
        return activites.stream().mapToDouble(ActiviteProgrammee::getCoutEstime).sum();
    }

    public void ajouterActivite(ActiviteProgrammee activite) {
        activite.setJour(this);
        activites.add(activite);
    }
}
