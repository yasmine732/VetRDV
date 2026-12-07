package appointment_service.client;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/** Un creneau horaire (Vet Service). statut vaut "LIBRE" quand il est disponible. */
@JsonIgnoreProperties(ignoreUnknown = true)
public record SlotDto(Long id, String debut, String fin, String statut) {
}
