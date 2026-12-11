package ma.pfa.tourisme.compte.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.PrimaryKeyJoinColumn;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import ma.pfa.tourisme.commun.entity.Devise;

@Entity
@Table(name = "voyageur")
@PrimaryKeyJoinColumn(name = "id")
@Getter
@Setter
@NoArgsConstructor
public class Voyageur extends Utilisateur {

    @Column(length = 10)
    private String langue;

    @Enumerated(EnumType.STRING)
    @Column(name = "devise_preferee", length = 3)
    private Devise devisePreferee;
}
