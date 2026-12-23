package com.vetrdv.contracts.messaging;
public record AppointmentEventMessage(Long appointmentId,Long ownerId,Long animalId,Long vetId,Long slotId,String eventType) { }
