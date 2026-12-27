package com.vetrdv.emergency.controller;
import com.vetrdv.emergency.client.MedicalRecordClient;
import com.vetrdv.emergency.dto.*;
import com.vetrdv.emergency.entity.Emergency;
import com.vetrdv.emergency.model.*;
import com.vetrdv.emergency.service.EmergencyService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;
@RestController @RequestMapping("/emergencies")
public class EmergencyController {
    private final EmergencyService service;
    public EmergencyController(EmergencyService service){this.service=service;}
    @PostMapping @ResponseStatus(HttpStatus.CREATED) public Emergency create(@Valid @RequestBody CreateEmergencyRequest request,@RequestHeader("X-User-Id") Long actorId,@RequestHeader("X-User-Role") String role){if(!"ADMIN".equals(role)&&(!"OWNER".equals(role)||!actorId.equals(request.ownerId())))throw new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.FORBIDDEN,"ownerId doit correspondre à l'utilisateur authentifié");return service.create(request);}
    @GetMapping public List<Emergency> all(@RequestParam(required=false) Long ownerId,@RequestParam(required=false) Long vetId,
            @RequestParam(name="statut",required=false) EmergencyStatus status,@RequestParam(required=false) EmergencyPriority priority,@RequestHeader("X-User-Id") Long actorId,@RequestHeader("X-User-Role") String role){return service.findAll(ownerId,vetId,status,priority,actorId,role);}
    @GetMapping("/{id}") public Emergency get(@PathVariable Long id,@RequestHeader("X-User-Id") Long actorId,@RequestHeader("X-User-Role") String role){var e=service.get(id);service.assertReadable(e,actorId,role);return e;}
    @PutMapping("/{id}") public Emergency update(@PathVariable Long id,@Valid @RequestBody CreateEmergencyRequest request,@RequestHeader("X-User-Id") Long actorId,@RequestHeader("X-User-Role") String role){var e=service.get(id);service.assertOwner(e,actorId,role);return service.update(id,request);}
    @PutMapping("/{id}/assign") public Emergency assign(@PathVariable Long id,@Valid @RequestBody AssignEmergencyRequest request,@RequestHeader("X-User-Id") Long actorId,@RequestHeader("X-User-Role") String role){return service.assign(id,request,actorId,role);}
    @PutMapping("/{id}/status") public Emergency status(@PathVariable Long id,@Valid @RequestBody StatusRequest request,@RequestHeader("X-User-Id") Long actorId,@RequestHeader("X-User-Role") String role){var e=service.get(id);service.assertVetOrAdmin(e,actorId,role);return service.status(id,request.status());}
    @PutMapping("/{id}/priority") public Emergency priority(@PathVariable Long id,@Valid @RequestBody PriorityRequest request,@RequestHeader("X-User-Id") Long actorId,@RequestHeader("X-User-Role") String role){return service.validatePriority(id,request.priority(),actorId,role);}
    @PutMapping("/{id}/cancel") public Emergency cancel(@PathVariable Long id,@RequestHeader("X-User-Id") Long actorId,@RequestHeader("X-User-Role") String role){var e=service.get(id);service.assertOwner(e,actorId,role);return service.cancel(id);}
    @GetMapping("/{id}/medical-history") public MedicalRecordClient.MedicalRecordDto medicalHistory(@PathVariable Long id,@RequestHeader("X-User-Id") Long actorId,@RequestHeader("X-User-Role") String role){var e=service.get(id);service.assertVetOrAdmin(e,actorId,role);return service.medicalHistory(id);}
}
