package com.vetrdv.contracts.messaging;
public record EmergencyEvent(Long emergencyId, Long ownerId, String eventType, String description) { }
