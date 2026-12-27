package appointment_service.client;

import appointment_service.exception.ServiceUnavailableException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.client.loadbalancer.LoadBalanced;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;

import java.util.List;

/**
 * Appel REST vers Vet Service (nom Eureka : "vetservice").
 * GET /slots/vet/{vetId} renvoie les creneaux du veterinaire, ou 404 si le veterinaire n'existe pas.
 */
@Component
public class VetClient {

    private final RestClient restClient;

    public VetClient(@LoadBalanced RestClient.Builder builder,
                     @Value("${vetrdv.services.vet:http://vetservice}") String baseUrl) {
        this.restClient = builder.baseUrl(baseUrl).build();
    }

    /** @return les creneaux du veterinaire, ou null si le veterinaire n'existe pas. */
    public List<SlotDto> findSlotsOfVet(Long vetId) {
        try {
            return restClient.get().uri("/slots/vet/{vetId}", vetId).retrieve()
                    .body(new ParameterizedTypeReference<List<SlotDto>>() { });
        } catch (HttpClientErrorException.NotFound e) {
            return null;
        } catch (RuntimeException e) {
            throw new ServiceUnavailableException("Vet Service est indisponible : impossible de verifier le creneau");
        }
    }
}
