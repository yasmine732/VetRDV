package com.awd.medicalrecordservice.client;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestHeader;
@FeignClient(name="appointment-service",path="/appointments")
public interface AppointmentClient { @GetMapping("/{id}") AppointmentDto find(@PathVariable Long id,@RequestHeader("X-User-Id") Long userId,@RequestHeader("X-User-Role") String role); record AppointmentDto(Long id,Long ownerId,Long animalId,Long vetId,String statut){} }
