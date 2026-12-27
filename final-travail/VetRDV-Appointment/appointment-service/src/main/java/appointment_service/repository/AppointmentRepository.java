package appointment_service.repository;

import appointment_service.entity.Appointment;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;

public interface AppointmentRepository extends MongoRepository<Appointment, Long> {
    List<Appointment> findByVetIdOrderByIdAsc(Long vetId);
    List<Appointment> findByOwnerIdOrderByIdAsc(Long ownerId);
    boolean existsBySlotIdAndStatutNot(Long slotId, appointment_service.enums.Statut statut);
    boolean existsByVetIdAndDateHeureAndStatutNot(Long vetId, java.time.LocalDateTime dateHeure, appointment_service.enums.Statut statut);
    List<Appointment> findByVetIdAndDateHeureBetween(Long vetId, java.time.LocalDateTime debut, java.time.LocalDateTime fin);
}
