package com.vetrdv.emergency.client;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestHeader;
@FeignClient(name="user-service", path="/internal/users")
public interface UserClient {
    @GetMapping("/{id}") UserDto findById(@PathVariable Long id, @RequestHeader("X-Internal-API-Key") String internalKey);
    record UserDto(Long id, String email, String role, String statut) { }
}
