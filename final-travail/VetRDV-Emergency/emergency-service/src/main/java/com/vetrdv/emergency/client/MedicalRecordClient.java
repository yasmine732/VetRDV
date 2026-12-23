package com.vetrdv.emergency.client;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestHeader;
@FeignClient(name="medicalrecordservice", path="/api/medical-records")
public interface MedicalRecordClient {
    @GetMapping("/animal/{animalId}") MedicalRecordDto findByAnimal(@PathVariable Long animalId,@RequestHeader("X-User-Id") Long userId,@RequestHeader("X-User-Role") String role);
    record MedicalRecordDto(Long id, Long animalId, String allergies, String medicalHistory, String notes) { }
}
