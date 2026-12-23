package appointment_service.client.fallback;

import appointment_service.client.UserClient;
import org.springframework.cloud.openfeign.FallbackFactory;
import org.springframework.stereotype.Component;

/** Fallback d'UserClient : utilisé quand l'appel à User Service échoue ou que le circuit est ouvert. */
@Component
public class UserClientFallbackFactory implements FallbackFactory<UserClient> {

    @Override
    public UserClient create(Throwable cause) {
        return new UserClient() {
            @Override
            public UserDto findUser(Long id, String key) {
                throw RemoteFallbacks.propagateOrUnavailable(cause, "User Service",
                        "impossible de vérifier l'utilisateur " + id);
            }
        };
    }
}
