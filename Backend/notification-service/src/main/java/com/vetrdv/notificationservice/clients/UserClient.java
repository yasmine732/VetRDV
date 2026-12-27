package com.vetrdv.notificationservice.clients;
import feign.FeignException;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestHeader;
import java.util.Map;
@FeignClient(name="user-service",path="/internal/users")
public interface UserClient {
 @GetMapping("/{id}") Map<String,Object> findUser(@PathVariable Long id,@RequestHeader("X-Internal-API-Key") String key);
 default Map<String,Object> findUserChecked(Long id,String key){try{return findUser(id,key);}catch(FeignException.NotFound e){return null;}}
 @GetMapping("/{id}/email") Map<String,String> findEmail(@PathVariable Long id,@RequestHeader("X-Internal-API-Key") String key);
}
