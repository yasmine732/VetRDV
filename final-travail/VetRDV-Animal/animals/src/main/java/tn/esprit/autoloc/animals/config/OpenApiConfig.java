package tn.esprit.autoloc.animals.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.servers.Server;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

/**
 * Swagger : le premier serveur est l'API Gateway,
 * donc le bouton Execute passe par elle (pas de blocage CORS).
 */
@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI animalsOpenApi() {
        return new OpenAPI().servers(List.of(
                new Server().url("http://localhost:8090/api").description("API Gateway (8090)"),
                new Server().url("http://localhost:8084").description("Acces direct au service (8084)")
        ));
    }
}
