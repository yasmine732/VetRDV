package appointment_service.client.fallback;

import appointment_service.client.AnimalClient;
import appointment_service.client.AnimalDto;
import org.springframework.cloud.openfeign.FallbackFactory;
import org.springframework.stereotype.Component;

/** Fallback d'AnimalClient : utilisé quand l'appel à Animal Service échoue ou que le circuit est ouvert. */
@Component
public class AnimalClientFallbackFactory implements FallbackFactory<AnimalClient> {

    @Override
    public AnimalClient create(Throwable cause) {
        return new AnimalClient() {
            @Override
            public AnimalDto findAnimal(Long id, Long userId, String role) {
                throw RemoteFallbacks.propagateOrUnavailable(cause, "Animal Service",
                        "impossible de vérifier l'animal " + id);
            }
        };
    }
}
