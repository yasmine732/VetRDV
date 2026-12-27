package appointment_service.client;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/** Les champs d'un animal (Animal Service) dont Appointment a besoin. Les autres sont ignores. */
@JsonIgnoreProperties(ignoreUnknown = true)
public record AnimalDto(Long id, String nom, Long ownerId) {
}
