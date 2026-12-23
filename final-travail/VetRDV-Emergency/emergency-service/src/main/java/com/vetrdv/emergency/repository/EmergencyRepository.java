package com.vetrdv.emergency.repository;
import com.vetrdv.emergency.entity.Emergency;
import com.vetrdv.emergency.model.EmergencyPriority;
import com.vetrdv.emergency.model.EmergencyStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
public interface EmergencyRepository extends JpaRepository<Emergency,Long> {
    List<Emergency> findByOwnerId(Long ownerId);
    List<Emergency> findByVetId(Long vetId);
    List<Emergency> findByStatus(EmergencyStatus status);
    List<Emergency> findByPriority(EmergencyPriority priority);
}
