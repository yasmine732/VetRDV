package appointment_service.exception;

import feign.FeignException;

/**
 * Exception métier créée par {@link appointment_service.client.VetRdvErrorDecoder}
 * quand un microservice appelé répond avec une erreur 5xx.
 *
 * Elle hérite de FeignException : les blocs catch(FeignException) existants continuent
 * de fonctionner (réponse 503), et le circuit breaker la compte comme un échec.
 */
public class RemoteServiceException extends FeignException {

    private final String methodKey;

    public RemoteServiceException(String methodKey, FeignException cause) {
        super(cause.status(),
                "Le microservice distant a répondu HTTP " + cause.status() + " (" + methodKey + ")",
                cause.request(), cause);
        this.methodKey = methodKey;
    }

    /** Méthode Feign appelée, par exemple AnimalClient#findAnimal(Long,Long,String). */
    public String getMethodKey() {
        return methodKey;
    }
}
