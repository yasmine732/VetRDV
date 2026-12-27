package appointment_service.dto;

/** Une tranche horaire d'un vétérinaire pour un jour donné : heure "09:30" et disponibilité. */
public record TimeSlotResponse(String heure, String dateHeure, boolean disponible) { }
