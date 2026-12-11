package ma.pfa.tourisme.exploration.repository;

import ma.pfa.tourisme.exploration.entity.Partenaire;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PartenaireRepository extends JpaRepository<Partenaire, Long> {
}
