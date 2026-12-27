package com.awd.medicalrecordservice.client;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestHeader;
@FeignClient(name="user-service",path="/internal/users")
public interface UserClient { @GetMapping("/{id}") UserDto find(@PathVariable Long id,@RequestHeader("X-Internal-API-Key") String key); record UserDto(Long id,String role,String statut){} }
