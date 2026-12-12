package ma.pfa.tourisme.planning.entity;

import jakarta.persistence.CascadeType;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import jakarta.persistence.Transient;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import ma.pfa.tourisme.commun.entity.Devise;
import ma.pfa.tourisme.compte.entity.Voyageur;
import ma.pfa.tourisme.exploration.entity.Ville;

@Entity
@Table(name = "voyage")
@Getter
@Setter
@NoArgsConstructor
public class Voyage {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 150)
    private String titre;

    /** Entre 1 et 14 jours. */
    @Column(name = "duree_jours", nullable = false)
    private int dureeJours;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 3)
    private Devise devise;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Standing standing;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private TypeCompagnon compagnons;

    @ElementCollection
    @CollectionTable(name = "voyage_thematique", joinColumns = @JoinColumn(name = "voyage_id"))
    @Enumerated(EnumType.STRING)
    @Column(name = "thematique", nullable = false, length = 30)
    private Set<Thematique> thematiques = EnumSet.noneOf(Thematique.class);

    @Column(name = "budget_global", nullable = false)
    private double budgetGlobal;

    @Column(name = "date_creation", nullable = false)
    private LocalDateTime dateCreation;

    @Column(name = "est_partage", nullable = false)
    private Boolean estPartage = Boolean.FALSE;

    @Column(name = "lien_partage", unique = true, length = 100)
    private String lienPartage;

    /** Voyageur qui planifie : seul un Voyageur connecté persiste un voyage. */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "voyageur_id", nullable = false)
    private Voyageur voyageur;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "destination_principale_id", nullable = false)
    private Ville destinationPrincipale;

    @ManyToMany
    @JoinTable(name = "voyage_etape",
            joinColumns = @JoinColumn(name = "voyage_id"),
            inverseJoinColumns = @JoinColumn(name = "ville_id"))
    private Set<Ville> etapes = new HashSet<>();

    @OneToMany(mappedBy = "voyage", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("numeroJour ASC")
    private List<JourItineraire> jours = new ArrayList<>();

    /** Attribut dérivé /budgetJournalier = budgetGlobal / dureeJours. */
    @Transient
    public double getBudgetJournalier() {
        return dureeJours > 0 ? budgetGlobal / dureeJours : 0;
    }

    /** Répartition fixe du budget global : 40 % hébergement, 30 % restauration, 30 % transports et visites. */
    public Map<PosteDepense, Double> calculerRepartition() {
        Map<PosteDepense, Double> repartition = new EnumMap<>(PosteDepense.class);
        for (PosteDepense poste : PosteDepense.values()) {
            repartition.put(poste, budgetGlobal * poste.getPart());
        }
        return repartition;
    }

    /**
     * Partage en lecture seule (EF-19) : crée le lien public au premier appel, le même lien ensuite.
     * Le lien est un UUID aléatoire, donc impossible à deviner.
     */
    public String partager() {
        if (lienPartage == null) {
            lienPartage = UUID.randomUUID().toString();
        }
        estPartage = Boolean.TRUE;
        return lienPartage;
    }

    public void ajouterJour(JourItineraire jour) {
        jour.setVoyage(this);
        jours.add(jour);
    }
}
