package com.vetrdv.emergency.dto;
import com.vetrdv.emergency.model.EmergencyPriority;
import jakarta.validation.constraints.NotNull;
public record PriorityRequest(@NotNull EmergencyPriority priority) { }
