package appointment_service.client;

import appointment_service.exception.RemoteServiceException;
import feign.FeignException;
import feign.Response;
import feign.codec.ErrorDecoder;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * ErrorDecoder Feign personnalisé : transforme les erreurs HTTP des autres microservices
 * en exceptions adaptées à Appointment.
 *
 *  - 4xx (404, 403, 409...) : on garde l'exception Feign standard (FeignException.NotFound...),
 *    utilisée par les règles métier (ex. animal introuvable -> 404) ;
 *  - 5xx : {@link RemoteServiceException}, comptée comme un échec par le circuit breaker
 *    et renvoyée au client en 503 Service Unavailable.
 */
public class VetRdvErrorDecoder implements ErrorDecoder {

    private static final Logger log = LoggerFactory.getLogger(VetRdvErrorDecoder.class);
    private final ErrorDecoder delegate = new ErrorDecoder.Default();

    @Override
    public Exception decode(String methodKey, Response response) {
        Exception exception = delegate.decode(methodKey, response);
        int status = response.status();
        if (status >= 500 && exception instanceof FeignException feignException) {
            log.warn("Appel Feign {} : erreur distante HTTP {} -> RemoteServiceException", methodKey, status);
            return new RemoteServiceException(methodKey, feignException);
        }
        log.info("Appel Feign {} : réponse HTTP {}", methodKey, status);
        return exception;
    }
}
