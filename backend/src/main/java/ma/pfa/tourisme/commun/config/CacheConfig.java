package ma.pfa.tourisme.commun.config;

import com.github.benmanes.caffeine.cache.Caffeine;
import java.time.Clock;
import java.time.Duration;
import java.time.ZoneId;
import org.springframework.cache.CacheManager;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.cache.caffeine.CaffeineCacheManager;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Caches Caffeine des appels externes (une durée par cache) et horloge de l'application. */
@Configuration
@EnableCaching
public class CacheConfig {

    /** Météo Open-Meteo : 30 min par coordonnées arrondies à 0,01°. */
    public static final String CACHE_METEO = "meteo";

    @Bean
    CacheManager cacheManager() {
        CaffeineCacheManager gestionnaire = new CaffeineCacheManager();
        gestionnaire.registerCustomCache(CACHE_METEO, Caffeine.newBuilder()
                .expireAfterWrite(Duration.ofMinutes(30))
                .maximumSize(1_000)
                .build());
        return gestionnaire;
    }

    /** Heure du Maroc : sert au calcul des événements à venir. */
    @Bean
    Clock horloge() {
        return Clock.system(ZoneId.of("Africa/Casablanca"));
    }
}
