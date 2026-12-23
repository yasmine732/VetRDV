package com.vetrdv.notificationservice.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springdoc.core.customizers.OperationCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.Set;

/**
 * Swagger : declare le token "Bearer" (JWT VetRDV ou token Keycloak) pour que le bouton
 * Authorize du portail Swagger de la Gateway (http://localhost:8090/swagger-ui.html)
 * envoie l'en-tete Authorization a chaque "Try it out".
 *
 * Les en-tetes X-User-Id / X-User-Role sont remplis par la Gateway a partir du token :
 * dans Swagger ils deviennent facultatifs (a saisir seulement en acces direct au service).
 */
@Configuration
public class SwaggerSecurityConfig {

    private static final String BEARER = "bearerAuth";
    private static final Set<String> GATEWAY_HEADERS = Set.of("X-User-Id", "X-User-Role");

    @Bean
    public OpenApiCustomizer bearerSecurityCustomizer() {
        return openApi -> {
            Components components = openApi.getComponents() != null ? openApi.getComponents() : new Components();
            components.addSecuritySchemes(BEARER, new SecurityScheme()
                    .type(SecurityScheme.Type.HTTP)
                    .scheme("bearer")
                    .bearerFormat("JWT")
                    .description("Token de POST /api/users/login ou access token Keycloak (realm vetrdv)"));
            openApi.setComponents(components);
            openApi.addSecurityItem(new SecurityRequirement().addList(BEARER));
        };
    }

    @Bean
    public OperationCustomizer gatewayHeadersCustomizer() {
        return (operation, handlerMethod) -> {
            if (operation.getParameters() != null) {
                operation.getParameters().stream()
                        .filter(p -> "header".equals(p.getIn()) && GATEWAY_HEADERS.contains(p.getName()))
                        .forEach(p -> {
                            p.setRequired(false);
                            p.setDescription("Rempli automatiquement par la Gateway a partir du token. "
                                    + "A saisir seulement en acces direct au service.");
                        });
            }
            return operation;
        };
    }
}
