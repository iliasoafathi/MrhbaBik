package ma.pfa.tourisme.compte.repository;

import ma.pfa.tourisme.compte.entity.Administrateur;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AdministrateurRepository extends JpaRepository<Administrateur, Long> {
}
