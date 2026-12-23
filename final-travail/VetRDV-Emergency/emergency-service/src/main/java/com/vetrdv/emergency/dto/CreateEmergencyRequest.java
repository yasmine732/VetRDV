package com.vetrdv.emergency.dto;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
public record CreateEmergencyRequest(@NotNull @Positive Long ownerId, @NotNull @Positive Long animalId,
        @NotBlank @Size(max=2000) String description, @Size(max=2000) String symptoms,
        @Size(max=500) String location) { }
