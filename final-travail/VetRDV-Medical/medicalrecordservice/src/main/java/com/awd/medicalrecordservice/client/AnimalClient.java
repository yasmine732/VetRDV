package com.awd.medicalrecordservice.client;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestHeader;
@FeignClient(name="animals",path="/animals")
public interface AnimalClient { @GetMapping("/{id}") AnimalDto find(@PathVariable Long id,@RequestHeader("X-User-Id") Long userId,@RequestHeader("X-User-Role") String role); record AnimalDto(Long id,Long ownerId,String nom){} }
