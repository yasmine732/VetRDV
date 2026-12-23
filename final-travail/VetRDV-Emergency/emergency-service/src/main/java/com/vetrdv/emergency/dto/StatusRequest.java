package com.vetrdv.emergency.dto;
import com.vetrdv.emergency.model.EmergencyStatus;
import jakarta.validation.constraints.NotNull;
public record StatusRequest(@NotNull EmergencyStatus status) { }
