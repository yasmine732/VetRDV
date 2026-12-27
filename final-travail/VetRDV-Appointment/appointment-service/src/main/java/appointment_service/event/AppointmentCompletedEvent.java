package appointment_service.event;

/** Publié quand le vétérinaire termine la consultation (statut DONE). */
public record AppointmentCompletedEvent(Long appointmentId, Long ownerId, Long animalId, Long vetId, Long slotId) { }
