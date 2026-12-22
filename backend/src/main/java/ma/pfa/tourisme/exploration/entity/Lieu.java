package ma.pfa.tourisme.exploration.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Inheritance;
import jakarta.persistence.InheritanceType;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import ma.pfa.tourisme.commun.geo.Position;
import lombok.AccessLevel;
import org.hibernate.annotations.Formula;
import org.hibernate.annotations.Generated;
import org.hibernate.generator.EventType;
import org.locationtech.jts.geom.Point;

@Entity
@Table(name = "lieu")
@Inheritance(strategy = InheritanceType.JOINED)
@Getter
@Setter
@NoArgsConstructor
public class Lieu {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 150)
    private String nom;

    /** Null pour un monument : les monuments ne sont pas une catégorie. */
    @Enumerated(EnumType.STRING)
    @Column(length = 20)
    private CategorieLieu categorie;

    private String adresse;

    @Column(nullable = false)
    private double latitude;

    @Column(nullable = false)
    private double longitude;

    private String horaires;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "ville_id", nullable = false)
    private Ville ville;

    /** Point PostGIS (SRID 4326) calculé par la base à partir de latitude/longitude. */
    @Generated(event = {EventType.INSERT, EventType.UPDATE})
    @Column(insertable = false, updatable = false)
    @Setter(AccessLevel.NONE)
    private Point geom;

    /** Attribut dérivé /noteMoyenne : moyenne des notes des avis, non stockée. */
    @Formula("(select avg(a.note) from avis a where a.lieu_id = id)")
    @Setter(AccessLevel.NONE)
    private Double noteMoyenne;

    /** Distance à vol d'oiseau, en mètres. */
    public double calculerDistance(double latitude, double longitude) {
        return new Position(latitude, longitude).distanceMetres(this.latitude, this.longitude);
    }
}
