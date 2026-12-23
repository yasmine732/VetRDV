package appointment_service.client.fallback;

import appointment_service.exception.RemoteServiceException;
import appointment_service.exception.ServiceUnavailableException;
import feign.FeignException;
import feign.RetryableException;
import feign.codec.DecodeException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Décision commune des fallbacks Feign.
 *
 * Le fallback est appelé pour toute exception levée pendant l'appel. On distingue :
 *  - une réponse métier du service (404, 403, 409, JSON illisible...) : on la relance telle quelle,
 *    pour garder les règles existantes (ex. animal introuvable -> 404) ;
 *  - une panne (service arrêté ou absent d'Eureka, erreur 5xx, délai dépassé, circuit ouvert) :
 *    réponse de secours = {@link ServiceUnavailableException}, donc un 503 avec un message clair.
 */
final class RemoteFallbacks {

    private static final Logger log = LoggerFactory.getLogger(RemoteFallbacks.class);

    private RemoteFallbacks() {
    }

    static RuntimeException propagateOrUnavailable(Throwable cause, String service, String detail) {
        if (cause instanceof DecodeException decodeException) {
            return decodeException;
        }
        if (cause instanceof FeignException feign && !(cause instanceof RetryableException)
                && !(cause instanceof RemoteServiceException) && feign.status() >= 400 && feign.status() < 500) {
            return feign;
        }
        if (cause instanceof RuntimeException runtime && cause.getClass().getName().startsWith("appointment_service.exception.")
                && !(cause instanceof RemoteServiceException)) {
            return runtime;
        }
        String reason = cause.getClass().getName().endsWith("CallNotPermittedException")
                ? "circuit breaker ouvert"
                : cause.getClass().getSimpleName();
        log.warn("Fallback {} ({}) : {}", service, reason, detail);
        return new ServiceUnavailableException(service + " indisponible (" + reason + ") : " + detail);
    }
}
