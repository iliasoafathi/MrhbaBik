package ma.pfa.tourisme.exploration.repository;

import java.util.Optional;
import ma.pfa.tourisme.exploration.entity.Monument;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MonumentRepository extends JpaRepository<Monument, Long> {

    Optional<Monument> findByCodeApiVision(String codeApiVision);
}
