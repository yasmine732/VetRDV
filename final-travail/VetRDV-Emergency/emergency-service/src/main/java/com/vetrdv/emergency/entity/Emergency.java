package com.vetrdv.emergency.entity;

import com.vetrdv.emergency.model.EmergencyPriority;
import com.vetrdv.emergency.model.EmergencyStatus;
import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name="emergencies", indexes={@Index(name="idx_emergency_owner",columnList="owner_id"),@Index(name="idx_emergency_vet",columnList="vet_id"),@Index(name="idx_emergency_status",columnList="status")})
public class Emergency {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
    @Version private Long version;
    @Column(name="owner_id",nullable=false) private Long ownerId;
    @Column(name="animal_id",nullable=false) private Long animalId;
    @Column(name="vet_id") private Long vetId;
    @Column(name="appointment_id") private Long appointmentId;
    @Column(nullable=false,length=2000) private String description;
    @Column(length=2000) private String symptoms;
    @Enumerated(EnumType.STRING) @Column(nullable=false,length=20) private EmergencyPriority priority;
    @Enumerated(EnumType.STRING) @Column(nullable=false,length=20) private EmergencyStatus status;
    @Column(length=500) private String location;
    private LocalDateTime createdAt;
    private LocalDateTime assignedAt;
    private LocalDateTime resolvedAt;
    private LocalDateTime updatedAt;
    @PrePersist void created(){createdAt=LocalDateTime.now();updatedAt=createdAt;if(status==null)status=EmergencyStatus.PENDING;if(priority==null)priority=EmergencyPriority.MEDIUM;}
    @PreUpdate void updated(){updatedAt=LocalDateTime.now();}
    public Long getId(){return id;} public Long getVersion(){return version;} public Long getOwnerId(){return ownerId;} public void setOwnerId(Long v){ownerId=v;} public Long getAnimalId(){return animalId;} public void setAnimalId(Long v){animalId=v;} public Long getVetId(){return vetId;} public void setVetId(Long v){vetId=v;} public Long getAppointmentId(){return appointmentId;} public void setAppointmentId(Long v){appointmentId=v;} public String getDescription(){return description;} public void setDescription(String v){description=v;} public String getSymptoms(){return symptoms;} public void setSymptoms(String v){symptoms=v;} public EmergencyPriority getPriority(){return priority;} public void setPriority(EmergencyPriority v){priority=v;} public EmergencyStatus getStatus(){return status;} public void setStatus(EmergencyStatus v){status=v;} public String getLocation(){return location;} public void setLocation(String v){location=v;} public LocalDateTime getCreatedAt(){return createdAt;} public LocalDateTime getUpdatedAt(){return updatedAt;} public LocalDateTime getAssignedAt(){return assignedAt;} public void setAssignedAt(LocalDateTime v){assignedAt=v;} public LocalDateTime getResolvedAt(){return resolvedAt;} public void setResolvedAt(LocalDateTime v){resolvedAt=v;}
}
