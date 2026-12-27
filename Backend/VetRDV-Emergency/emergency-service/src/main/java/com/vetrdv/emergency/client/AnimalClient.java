package com.vetrdv.emergency.client;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestHeader;
@FeignClient(name="animals", path="/animals")
public interface AnimalClient {
    @GetMapping("/{id}") AnimalDto findById(@PathVariable Long id,@RequestHeader("X-User-Id") Long userId,@RequestHeader("X-User-Role") String role);
    @JsonIgnoreProperties(ignoreUnknown=true) record AnimalDto(Long id, Long ownerId, String nom) { }
}
