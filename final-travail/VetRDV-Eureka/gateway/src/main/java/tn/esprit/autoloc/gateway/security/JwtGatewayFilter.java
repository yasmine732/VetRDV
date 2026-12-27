package tn.esprit.autoloc.gateway.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.ReactiveJwtDecoder;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * Filtre global de securite de la Gateway.
 *
 * Accepte deux sortes de tokens "Authorization: Bearer ..." :
 *  1. le JWT VetRDV signe par User Service (HS256, jwt.secret) ;
 *  2. un access token Keycloak (realm vetrdv), verifie avec les cles publiques du realm
 *     (signature, emetteur, expiration) - voir {@link KeycloakConfig}.
 *
 * Dans les deux cas : memes regles de roles ({@link #authorized}), puis la Gateway transmet
 * X-User-Id, X-User-Role et X-Auth-Provider (vetrdv ou keycloak) aux microservices.
 */
@Component
public class JwtGatewayFilter implements GlobalFilter, Ordered {
    private static final Logger log = LoggerFactory.getLogger(JwtGatewayFilter.class);
    /** Si un utilisateur Keycloak a plusieurs roles, le plus fort l'emporte. */
    private static final List<String> ROLE_PRIORITY = List.of("ADMIN", "VET", "OWNER");

    @Value("${internal.api.key:}")
    private String internalKey;
    @Value("${USER_INTERNAL_URL:http://localhost:8081}")
    private String usersUrl;
    private final javax.crypto.SecretKey key;
    private final ObjectProvider<ReactiveJwtDecoder> keycloakDecoder;
    private final boolean keycloakEnabled;

    public JwtGatewayFilter(@Value("${jwt.secret}") String secret,
                            ObjectProvider<ReactiveJwtDecoder> keycloakDecoder,
                            @Value("${vetrdv.keycloak.enabled:true}") boolean keycloakEnabled) {
        this.key=Keys.hmacShaKeyFor(Decoders.BASE64.decode(secret));
        this.keycloakDecoder=keycloakDecoder;
        this.keycloakEnabled=keycloakEnabled;
    }
    @Override public int getOrder(){return -100;}
    @Override public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain){
        var request=exchange.getRequest();String path=request.getURI().getPath();HttpMethod method=request.getMethod();
        if(method==HttpMethod.OPTIONS||publicPath(path,method)) return chain.filter(exchange);
        String auth=request.getHeaders().getFirst("Authorization");
        if(auth==null||!auth.startsWith("Bearer ")) return reject(exchange,HttpStatus.UNAUTHORIZED);
        String token=auth.substring(7).trim();

        // 1) JWT VetRDV (emis par User Service au login)
        Identity vetrdv=verifyVetRdvToken(token);
        if(vetrdv!=null) return forward(exchange,chain,path,method,vetrdv);

        // 2) Access token Keycloak
        ReactiveJwtDecoder decoder=keycloakEnabled?keycloakDecoder.getIfAvailable():null;
        if(decoder==null) return reject(exchange,HttpStatus.UNAUTHORIZED);
        return Mono.defer(() -> decoder.decode(token))
                .flatMap(this::linkedIdentity)
                .onErrorResume(error->{log.debug("Token Keycloak refuse : {}",error.getMessage());return Mono.just(Optional.empty());})
                .flatMap(identity->identity.isPresent()
                        ?forward(exchange,chain,path,method,identity.get())
                        :reject(exchange,HttpStatus.UNAUTHORIZED));
    }

    /** Token VetRDV : signature HS256 valide + claims role et userId. Sinon null. */
    private Identity verifyVetRdvToken(String token){
        try{
            Claims claims=Jwts.parser().verifyWith(key).build().parseSignedClaims(token).getPayload();
            String role=claims.get("role",String.class);Object rawId=claims.get("userId");
            if(role==null||!(rawId instanceof Number number))return null;
            return new Identity(number.longValue(),role,"vetrdv",claims.getSubject());
        }catch(Exception invalid){return null;}
    }

    /**
     * Token Keycloak : role lu dans realm_access.roles (ou resource_access.gateway.roles)
     * et userId lu dans le claim "userId" (attribut utilisateur = id du compte dans user_db).
     * Les comptes humains sont aussi verifies dans User Service.
     */
    private record Account(Long id, String email, String role, String statut) {}

    private Mono<Optional<Identity>> linkedIdentity(Jwt jwt) {
        // Client Credentials exercise: no human identity and no administrator privileges.
        if ("gateway".equals(jwt.getClaimAsString("azp"))
                && "service-account-gateway".equals(jwt.getClaimAsString("preferred_username"))
                && jwt.getAudience().contains("gateway") && Long.valueOf(0).equals(toLong(jwt.getClaims().get("userId"))))
            return Mono.just(Optional.of(new Identity(0L, "SERVICE", "keycloak", null)));
        Identity identity = fromKeycloak(jwt);
        if (identity == null || internalKey.isBlank() || !jwt.getAudience().contains("gateway"))
            return Mono.just(Optional.empty());
        return org.springframework.web.reactive.function.client.WebClient.create(usersUrl)
            .get().uri("/internal/users/{id}", identity.userId())
            .header("X-Internal-API-Key", internalKey)
            .retrieve().bodyToMono(Account.class).timeout(java.time.Duration.ofSeconds(5))
            .filter(account -> identity.userId().equals(account.id())
                && identity.role().equals(account.role()) && "ACTIVE".equals(account.statut())
                && account.email().equalsIgnoreCase(jwt.getClaimAsString("email")))
            .map(account -> Optional.of(new Identity(account.id(), account.role(), "keycloak", account.email())))
            .defaultIfEmpty(Optional.empty());
    }

    private Identity fromKeycloak(Jwt jwt){
        String role=keycloakRole(jwt);
        if(role==null)return null;
        Long userId=toLong(jwt.getClaims().get("userId"));
        if(userId==null || userId<=0)return null;
        return new Identity(userId,role,"keycloak",null);
    }
    private String keycloakRole(Jwt jwt){
        Set<String> roles=new HashSet<>();
        addRoles(roles,jwt.getClaims().get("realm_access"));
        Object resourceAccess=jwt.getClaims().get("resource_access");
        if(resourceAccess instanceof Map<?,?> clients)addRoles(roles,clients.get("gateway"));
        for(String candidate:ROLE_PRIORITY)if(roles.contains(candidate))return candidate;
        return null;
    }
    private void addRoles(Set<String> target,Object access){
        if(access instanceof Map<?,?> map&&map.get("roles") instanceof Collection<?> values)
            for(Object value:values)if(value!=null)target.add(normalizeRole(value.toString()));
    }
    /** Accepte aussi les noms de roles de l'atelier : admin -> ADMIN, user -> OWNER. */
    private String normalizeRole(String role){
        String upper=role.trim().toUpperCase(Locale.ROOT);
        return "USER".equals(upper)?"OWNER":upper;
    }
    private Long toLong(Object value){
        if(value instanceof Number number)return number.longValue();
        if(value instanceof String text&&!text.isBlank()){
            try{return Long.valueOf(text.trim());}catch(NumberFormatException e){return null;}
        }
        return null;
    }

    /** Verifie le role pour cette route, puis transmet l'identite aux microservices. */
    private Mono<Void> forward(ServerWebExchange exchange,GatewayFilterChain chain,String path,HttpMethod method,Identity identity){
        if(!authorized(path,method,identity.role(),identity.userId()))return reject(exchange,HttpStatus.FORBIDDEN);
        var authenticated=exchange.getRequest().mutate().headers(h->{
            if ("keycloak".equals(identity.provider()) && path.startsWith("/api/users")) {
                // User Service verifies its own short-lived internal JWT.
                String internal = Jwts.builder().subject(identity.email())
                    .claim("role",identity.role()).claim("userId",identity.userId())
                    .expiration(new java.util.Date(System.currentTimeMillis()+30000))
                    .signWith(key).compact();
                h.setBearerAuth(internal);
            }
            h.remove("X-User-Id");h.remove("X-User-Role");h.remove("X-Auth-Provider");
            h.set("X-User-Id",identity.userId().toString());h.set("X-User-Role",identity.role());h.set("X-Auth-Provider",identity.provider());
        }).build();
        return chain.filter(exchange.mutate().request(authenticated).build());
    }

    private record Identity(Long userId,String role,String provider,String email){}

    private boolean publicPath(String path,HttpMethod method){
        return path.equals("/api/users/login")||(path.equals("/api/users")&&method==HttpMethod.POST)
                ||path.startsWith("/swagger-ui")||path.startsWith("/v3/api-docs")||path.startsWith("/docs/")
                ||path.startsWith("/webjars/")||path.equals("/actuator/health")||path.equals("/actuator/info");
    }
    private boolean authorized(String path,HttpMethod method,String role,Long userId){
        if ("SERVICE".equals(role)) return method==HttpMethod.GET && path.equals("/api/clinics");
        if(path.equals("/api/users/login")||path.equals("/api/users")&&method==HttpMethod.POST)return true;
        if(path.equals("/api/users/admin"))return role.equals("ADMIN");
        if(path.equals("/api/users")&&method==HttpMethod.GET)return role.equals("ADMIN");
        if(path.matches("/api/users/\\d+")&&method==HttpMethod.GET){return role.equals("ADMIN")||path.endsWith("/"+userId);}
        if(path.matches("/api/users/\\d+")&&(method==HttpMethod.PUT||method==HttpMethod.DELETE))return role.equals("ADMIN");
        if(path.startsWith("/api/appointments")){
            if(method==HttpMethod.POST)return role.equals("OWNER")||role.equals("ADMIN");
            if(path.endsWith("/status"))return role.equals("VET")||role.equals("ADMIN");
            if(path.endsWith("/priority"))return role.equals("VET")||role.equals("ADMIN");
            if(path.endsWith("/cancel"))return role.equals("OWNER")||role.equals("VET")||role.equals("ADMIN");
        }
        if(path.startsWith("/api/emergencies")){
            if(method==HttpMethod.POST)return role.equals("OWNER")||role.equals("ADMIN");
            if(path.endsWith("/assign"))return role.equals("VET")||role.equals("ADMIN");
            if(path.endsWith("/status"))return role.equals("VET")||role.equals("ADMIN");
            if(path.endsWith("/cancel"))return role.equals("OWNER")||role.equals("VET")||role.equals("ADMIN");
        }
        if(path.startsWith("/api/medical-records")){
            if(method==HttpMethod.GET&&path.contains("/animal/"))return Set.of("OWNER","VET","ADMIN").contains(role);
            return role.equals("VET")||role.equals("ADMIN");
        }
        if(path.startsWith("/api/consultations")||path.startsWith("/api/vaccinations")||path.startsWith("/api/prescriptions"))return role.equals("VET")||role.equals("ADMIN");
        if(path.startsWith("/api/animals")&&(method==HttpMethod.POST||method==HttpMethod.PUT||method==HttpMethod.DELETE))return role.equals("OWNER")||role.equals("ADMIN");
        if(path.startsWith("/api/templates")&&(method==HttpMethod.POST||method==HttpMethod.PUT||method==HttpMethod.DELETE))return role.equals("VET")||role.equals("ADMIN");
        if((path.startsWith("/api/vets")||path.startsWith("/api/slots")||path.startsWith("/api/clinics"))&&(method==HttpMethod.POST||method==HttpMethod.PUT||method==HttpMethod.DELETE))return role.equals("VET")||role.equals("ADMIN");
        if((path.startsWith("/api/medical-records")||path.startsWith("/api/consultations")||path.startsWith("/api/vaccinations")||path.startsWith("/api/prescriptions"))&&(method==HttpMethod.POST||method==HttpMethod.PUT||method==HttpMethod.DELETE))return role.equals("VET")||role.equals("ADMIN");
        return Set.of("OWNER","VET","ADMIN").contains(role);
    }
    private Mono<Void> reject(ServerWebExchange exchange,HttpStatus status){exchange.getResponse().setStatusCode(status);return exchange.getResponse().setComplete();}
}
