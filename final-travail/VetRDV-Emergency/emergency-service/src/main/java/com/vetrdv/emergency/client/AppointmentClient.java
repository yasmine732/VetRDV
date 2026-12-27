package com.vetrdv.emergency.client;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestParam;
import java.util.List;
import java.util.Map;
@FeignClient(name="appointment-service", path="/appointments")
public interface AppointmentClient {
    @PostMapping AppointmentDto create(@RequestBody AppointmentRequest request,@RequestHeader("X-User-Id") Long userId,@RequestHeader("X-User-Role") String role);
    /** Heures libres d'un vétérinaire pour un jour (horaires fixes, tranches de 30 min). */
    @GetMapping("/availability") List<TimeSlotDto> availability(@RequestParam("vetId") Long vetId,@RequestParam("date") String date);
    @PutMapping("/{id}/status") AppointmentDto status(@PathVariable("id") Long id,@RequestBody Map<String,String> body,@RequestHeader("X-User-Id") Long userId,@RequestHeader("X-User-Role") String role);
    record AppointmentRequest(Long ownerId, Long animalId, Long vetId, Long slotId, String dateHeure, String motif) { }
    @JsonIgnoreProperties(ignoreUnknown=true) record AppointmentDto(Long id, Long ownerId, Long animalId, Long vetId, Long slotId, String dateHeure, String motif, String statut) { }
    @JsonIgnoreProperties(ignoreUnknown=true) record TimeSlotDto(String heure, String dateHeure, boolean disponible) { }
}
