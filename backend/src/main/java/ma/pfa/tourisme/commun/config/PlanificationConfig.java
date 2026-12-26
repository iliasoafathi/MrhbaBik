package ma.pfa.tourisme.commun.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

/** Active les tâches planifiées ({@code @Scheduled}). */
@Configuration
@EnableScheduling
public class PlanificationConfig {
}
