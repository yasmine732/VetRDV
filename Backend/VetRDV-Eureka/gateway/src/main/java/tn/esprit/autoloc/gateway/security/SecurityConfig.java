package tn.esprit.autoloc.gateway.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.reactive.EnableWebFluxSecurity;
import org.springframework.security.config.web.server.ServerHttpSecurity;
import org.springframework.security.web.server.SecurityWebFilterChain;

/**
 * Configuration Spring Security (WebFlux) de la Gateway.
 *
 * Spring Security ne bloque rien ici : la verification des tokens et des roles est faite
 * par {@link JwtGatewayFilter}, qui accepte deux sortes de tokens (JWT VetRDV et Keycloak).
 * Si on laissait oauth2ResourceServer() dans cette chaine, les anciens tokens VetRDV
 * seraient refuses avec 401 avant d'arriver au filtre.
 */
@Configuration
@EnableWebFluxSecurity
public class SecurityConfig {

    @Bean
    public SecurityWebFilterChain securityWebFilterChain(ServerHttpSecurity http) {
        return http
                .csrf(ServerHttpSecurity.CsrfSpec::disable)
                .httpBasic(ServerHttpSecurity.HttpBasicSpec::disable)
                .formLogin(ServerHttpSecurity.FormLoginSpec::disable)
                .logout(ServerHttpSecurity.LogoutSpec::disable)
                .authorizeExchange(exchanges -> exchanges.anyExchange().permitAll())
                .build();
    }
}
