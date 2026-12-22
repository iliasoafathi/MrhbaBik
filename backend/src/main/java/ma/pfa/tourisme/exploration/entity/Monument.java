package ma.pfa.tourisme.exploration.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.PrimaryKeyJoinColumn;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "monument")
@PrimaryKeyJoinColumn(name = "id")
@Getter
@Setter
@NoArgsConstructor
public class Monument extends Lieu {

    @Column(columnDefinition = "text")
    private String histoire;

    @Column(length = 100)
    private String epoque;

    @Column(name = "style_architectural", length = 100)
    private String styleArchitectural;

    /** Code renvoyé par service-ia lors de la reconnaissance. */
    @Column(name = "code_api_vision", nullable = false, unique = true, length = 50)
    private String codeApiVision;

    /** Nom envoyé à service-ia, qui reconnaît mieux les noms anglais ; facultatif, jamais affiché. */
    @Column(name = "nom_anglais", length = 150)
    private String nomAnglais;

    public FicheCulturelle getFicheCulturelle() {
        return new FicheCulturelle(histoire, epoque, styleArchitectural);
    }
}
