package com.vetrdv.emergency.client;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
@FeignClient(name="appointment-service", path="/appointments")
public interface AppointmentClient {
    @PostMapping AppointmentDto create(@RequestBody AppointmentRequest request,@RequestHeader("X-User-Id") Long userId,@RequestHeader("X-User-Role") String role);
    record AppointmentRequest(Long ownerId, Long animalId, Long vetId, Long slotId, String motif) { }
    record AppointmentDto(Long id, Long ownerId, Long animalId, Long vetId, Long slotId, String motif, String statut) { }
}
