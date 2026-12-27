package appointment_service.client.fallback;

import appointment_service.client.SlotDto;
import appointment_service.client.VetClient;
import org.springframework.cloud.openfeign.FallbackFactory;
import org.springframework.stereotype.Component;

import java.util.List;

/** Fallback de VetClient : utilisé quand l'appel à Vet Service échoue ou que le circuit est ouvert. */
@Component
public class VetClientFallbackFactory implements FallbackFactory<VetClient> {

    @Override
    public VetClient create(Throwable cause) {
        return new VetClient() {
            @Override
            public List<SlotDto> findSlots(Long vetId) {
                throw RemoteFallbacks.propagateOrUnavailable(cause, "Vet Service",
                        "impossible de lire les créneaux du vétérinaire " + vetId);
            }

            @Override
            public VetDto findVet(Long vetId) {
                throw RemoteFallbacks.propagateOrUnavailable(cause, "Vet Service",
                        "impossible de vérifier le vétérinaire " + vetId);
            }
        };
    }
}
