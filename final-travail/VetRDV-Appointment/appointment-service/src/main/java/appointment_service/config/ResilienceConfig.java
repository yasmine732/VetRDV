package appointment_service.config;

import appointment_service.exception.ConflictException;
import appointment_service.exception.ForbiddenException;
import appointment_service.exception.ResourceNotFoundException;
import feign.FeignException;
import feign.codec.DecodeException;
import io.github.resilience4j.circuitbreaker.CircuitBreakerConfig;
import io.github.resilience4j.timelimiter.TimeLimiterConfig;
import org.springframework.cloud.circuitbreaker.resilience4j.Resilience4JCircuitBreakerFactory;
import org.springframework.cloud.circuitbreaker.resilience4j.Resilience4JConfigBuilder;
import org.springframework.cloud.client.circuitbreaker.Customizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Duration;

/**
 * Réglages Resilience4j appliqués à chaque circuit breaker des clients Feign.
 *
 * Sur les 10 derniers appels (5 au minimum), si au moins 50 % échouent (service arrêté,
 * absent d'Eureka, erreur 5xx, délai dépassé), le circuit s'ouvre pendant 20 s : les appels
 * vont directement au fallback, sans attendre le service en panne. Ensuite 2 appels d'essai
 * décident de le refermer.
 *
 * Les erreurs métier (404, 403, 409, 400, JSON illisible) ne sont pas des pannes : elles
 * sont ignorées par le circuit.
 */
@Configuration
public class ResilienceConfig {

    @Bean
    @SuppressWarnings("unchecked")
    public Customizer<Resilience4JCircuitBreakerFactory> defaultCircuitBreakerCustomizer() {
        CircuitBreakerConfig circuitBreaker = CircuitBreakerConfig.custom()
                .slidingWindowSize(10)
                .minimumNumberOfCalls(5)
                .failureRateThreshold(50)
                .waitDurationInOpenState(Duration.ofSeconds(20))
                .permittedNumberOfCallsInHalfOpenState(2)
                .ignoreExceptions(
                        FeignException.NotFound.class, FeignException.BadRequest.class,
                        FeignException.Unauthorized.class, FeignException.Forbidden.class,
                        FeignException.Conflict.class, DecodeException.class,
                        ResourceNotFoundException.class, ForbiddenException.class, ConflictException.class)
                .build();
        // Plus long que les délais Feign (connexion 3 s + lecture 5 s) : c'est Feign qui coupe en premier.
        TimeLimiterConfig timeLimiter = TimeLimiterConfig.custom()
                .timeoutDuration(Duration.ofSeconds(10))
                .build();
        return factory -> factory.configureDefault(id -> new Resilience4JConfigBuilder(id)
                .circuitBreakerConfig(circuitBreaker)
                .timeLimiterConfig(timeLimiter)
                .build());
    }
}
