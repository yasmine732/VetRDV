
package com.awd.medicalrecordservice.service;

import com.awd.medicalrecordservice.entity.Consultation;
import com.awd.medicalrecordservice.entity.MedicalRecord;
import com.awd.medicalrecordservice.repository.ConsultationRepository;
import com.awd.medicalrecordservice.repository.MedicalRecordRepository;
import com.awd.medicalrecordservice.client.AppointmentClient;
import com.awd.medicalrecordservice.client.UserClient;
import com.awd.medicalrecordservice.client.VetClient;
import org.springframework.beans.factory.annotation.Value;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class ConsultationService {

    private final ConsultationRepository consultationRepository;
    private final MedicalRecordRepository medicalRecordRepository;
    private final VetClient vets;
    private final UserClient users;
    private final AppointmentClient appointments;
    private final String internalKey;

    public ConsultationService(
            ConsultationRepository consultationRepository,
            MedicalRecordRepository medicalRecordRepository, VetClient vets, UserClient users,
            AppointmentClient appointments, @Value("${internal.api.key}") String internalKey) {
        this.consultationRepository = consultationRepository;
        this.medicalRecordRepository = medicalRecordRepository;
        this.vets=vets;this.users=users;this.appointments=appointments;this.internalKey=internalKey;
    }

    // CREATE
    public Consultation create(
            Long medicalRecordId,
            Consultation consultation) {

        MedicalRecord medicalRecord = medicalRecordRepository
                .findById(medicalRecordId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Dossier medical introuvable"
                ));

        consultation.setId(null);
        consultation.setMedicalRecord(medicalRecord);
        verifierLiens(consultation, medicalRecord);

        return consultationRepository.save(consultation);
    }

    // READ ALL
    public List<Consultation> findAll() {
        return consultationRepository.findAll();
    }

    // READ BY ID
    public Consultation findById(Long id) {
        return consultationRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Consultation introuvable"
                ));
    }

    // READ BY MEDICAL RECORD
    public List<Consultation> findByMedicalRecordId(
            Long medicalRecordId) {

        return consultationRepository
                .findByMedicalRecord_Id(medicalRecordId);
    }

    // READ BY VETERINARIAN
    public List<Consultation> findByVeterinarianId(
            Long veterinarianId) {

        return consultationRepository
                .findByVeterinarianId(veterinarianId);
    }

    // UPDATE
    public Consultation update(
            Long id,
            Consultation updatedConsultation) {

        Consultation existing = findById(id);

        existing.setVeterinarianId(
                updatedConsultation.getVeterinarianId());
        existing.setAppointmentId(
                updatedConsultation.getAppointmentId());
        existing.setConsultationDate(
                updatedConsultation.getConsultationDate());
        existing.setReason(updatedConsultation.getReason());
        existing.setDiagnosis(updatedConsultation.getDiagnosis());
        existing.setTreatment(updatedConsultation.getTreatment());
        existing.setNotes(updatedConsultation.getNotes());

        return consultationRepository.save(existing);
    }

    // DELETE
    public void delete(Long id) {
        Consultation existing = findById(id);
        consultationRepository.delete(existing);
    }

    private void verifierLiens(Consultation consultation, MedicalRecord record) {
        if (consultation.getVeterinarianId() != null) {
            try {
                var vet=vets.find(consultation.getVeterinarianId());
                if (vet==null) throw new ResponseStatusException(HttpStatus.NOT_FOUND,"Vétérinaire introuvable");
                var user=users.find(vet.userId(),internalKey);
                if (user==null || !"VET".equals(user.role()) || user.statut()!=null && !"ACTIVE".equalsIgnoreCase(user.statut()) && !"ACTIF".equalsIgnoreCase(user.statut()))
                    throw new ResponseStatusException(HttpStatus.FORBIDDEN,"Un compte VET actif est requis");
            } catch(feign.FeignException.NotFound e){throw new ResponseStatusException(HttpStatus.NOT_FOUND,"Vétérinaire ou utilisateur introuvable",e);}
            catch(feign.FeignException e){throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,"Vet/User Service indisponible",e);}
        }
        if (consultation.getAppointmentId()!=null) {
            try {
                if(consultation.getVeterinarianId()==null)throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"veterinarianId est requis pour vérifier le rendez-vous");
                var vet=vets.find(consultation.getVeterinarianId());
                var appointment=appointments.find(consultation.getAppointmentId(),vet.userId(),"VET");
                if (appointment==null || !record.getAnimalId().equals(appointment.animalId())) throw new ResponseStatusException(HttpStatus.CONFLICT,"Le rendez-vous ne concerne pas cet animal");
                if (consultation.getVeterinarianId()!=null && !consultation.getVeterinarianId().equals(appointment.vetId())) throw new ResponseStatusException(HttpStatus.CONFLICT,"Le vétérinaire ne correspond pas au rendez-vous");
            } catch(feign.FeignException.NotFound e){throw new ResponseStatusException(HttpStatus.NOT_FOUND,"Rendez-vous introuvable",e);}
            catch(feign.FeignException e){throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,"Appointment Service indisponible",e);}
        }
    }
}
