package ma.pfa.tourisme.exploration.repository;

import ma.pfa.tourisme.exploration.entity.CategorieLieu;
import java.util.List;
import org.springframework.data.domain.Limit;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import ma.pfa.tourisme.exploration.entity.Lieu;
import org.springframework.data.jpa.repository.JpaRepository;

public interface LieuRepository extends JpaRepository<Lieu, Long> {

    Page<Lieu> findByVilleIdAndCategorie(Long villeId, CategorieLieu categorie, Pageable pageable);

    /** Quelques lieux d'une catégorie dans une ville (suggestions du tableau de bord). */
    List<Lieu> findByVilleIdAndCategorieOrderByNomAsc(Long villeId, CategorieLieu categorie, Limit limite);
}
