package appointment_service.client;
import feign.FeignException;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestHeader;
@FeignClient(name="user-service",path="/internal/users",fallbackFactory=appointment_service.client.fallback.UserClientFallbackFactory.class)
public interface UserClient {
 @GetMapping("/{id}") UserDto findUser(@PathVariable Long id,@RequestHeader("X-Internal-API-Key") String key);
 record UserDto(Long id,String email,String role,String statut){}
 default UserDto findUserChecked(Long id,String key){try{return findUser(id,key);}catch(FeignException.NotFound e){return null;}}
}
