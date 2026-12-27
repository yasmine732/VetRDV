package appointment_service.config;

import org.springframework.cloud.client.loadbalancer.LoadBalanced;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.context.annotation.Scope;
import org.springframework.web.client.RestClient;

/**
 * Deux clients HTTP :
 *
 * 1. restClientBuilder (@Primary) : un client NORMAL. C'est lui que Spring et le client Eureka
 *    utilisent par defaut, par exemple pour s'enregistrer sur http://localhost:8761.
 *
 * 2. loadBalancedRestClientBuilder (@LoadBalanced) : pour appeler les autres microservices.
 *    L'adresse http://animals ou http://vetservice est un NOM d'application Eureka :
 *    Spring Cloud LoadBalancer demande a Eureka l'IP et le port du service, puis repartit
 *    les appels entre ses instances. Aucune adresse n'est ecrite en dur.
 *
 * Sans le client @Primary, Eureka utiliserait le client @LoadBalanced et chercherait
 * un service nomme "localhost" : l'enregistrement echouerait.
 * Scope prototype : chaque injection recoit son propre builder (un builder est modifiable).
 */
@Configuration
public class RestClientConfig {

    @Bean
    @Primary
    @Scope("prototype")
    public RestClient.Builder restClientBuilder() {
        return RestClient.builder();
    }

    @Bean
    @LoadBalanced
    @Scope("prototype")
    public RestClient.Builder loadBalancedRestClientBuilder() {
        return RestClient.builder();
    }
}
