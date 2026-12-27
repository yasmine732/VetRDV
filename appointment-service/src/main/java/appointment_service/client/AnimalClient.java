package appointment_service.client;

import appointment_service.exception.ServiceUnavailableException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.client.loadbalancer.LoadBalanced;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;

/**
 * Appel REST vers Animal Service (nom Eureka : "animals").
 * GET /animals/{id} renvoie l'animal, ou un corps vide (null) s'il n'existe pas.
 */
@Component
public class AnimalClient {

    private final RestClient restClient;

    public AnimalClient(@LoadBalanced RestClient.Builder builder,
                        @Value("${vetrdv.services.animal:http://animals}") String baseUrl) {
        this.restClient = builder.baseUrl(baseUrl).build();
    }

    /** @return l'animal, ou null s'il n'existe pas. */
    public AnimalDto findAnimal(Long animalId) {
        try {
            return restClient.get().uri("/animals/{id}", animalId).retrieve().body(AnimalDto.class);
        } catch (HttpClientErrorException.NotFound e) {
            return null;
        } catch (RuntimeException e) {
            throw new ServiceUnavailableException("Animal Service est indisponible : impossible de verifier l'animal " + animalId);
        }
    }
}
