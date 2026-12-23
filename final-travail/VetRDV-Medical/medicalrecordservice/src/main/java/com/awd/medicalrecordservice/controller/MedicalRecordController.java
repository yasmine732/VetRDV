
package com.awd.medicalrecordservice.controller;

import com.awd.medicalrecordservice.entity.MedicalRecord;
import com.awd.medicalrecordservice.service.MedicalRecordService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/medical-records")
public class MedicalRecordController {

    private final MedicalRecordService service;

    public MedicalRecordController(MedicalRecordService service) {
        this.service = service;
    }

    // CREATE
    @PostMapping
    public ResponseEntity<MedicalRecord> create(
            @RequestBody MedicalRecord medicalRecord,@RequestHeader("X-User-Id") Long actorId,@RequestHeader("X-User-Role") String role) {

        MedicalRecord created = service.create(medicalRecord,actorId,role);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    // READ ALL
    @GetMapping
    public List<MedicalRecord> findAll(@RequestHeader("X-User-Role") String role) {
        return service.findAll(role);
    }

    // READ BY ID
    @GetMapping("/{id}")
    public MedicalRecord findById(@PathVariable Long id,@RequestHeader("X-User-Role") String role) {
        if(!"VET".equals(role)&&!"ADMIN".equals(role))throw new org.springframework.web.server.ResponseStatusException(HttpStatus.FORBIDDEN,"Vétérinaire ou administrateur requis");
        return service.findById(id);
    }

    // READ BY ANIMAL ID
    @GetMapping("/animal/{animalId}")
    public MedicalRecord findByAnimalId(@PathVariable Long animalId,@RequestHeader("X-User-Id") Long actorId,@RequestHeader("X-User-Role") String role) {
        return service.findByAnimalId(animalId,actorId,role);
    }

    // UPDATE
    @PutMapping("/{id}")
    public MedicalRecord update(
            @PathVariable Long id,
            @RequestBody MedicalRecord medicalRecord,@RequestHeader("X-User-Id") Long actorId,@RequestHeader("X-User-Role") String role) {

        return service.update(id, medicalRecord,actorId,role);
    }

    // DELETE
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }
}
