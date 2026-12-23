
package com.awd.medicalrecordservice.service;

import com.awd.medicalrecordservice.entity.MedicalRecord;
import com.awd.medicalrecordservice.repository.MedicalRecordRepository;
import com.awd.medicalrecordservice.client.AnimalClient;
import com.awd.medicalrecordservice.client.UserClient;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class MedicalRecordService {

    private final MedicalRecordRepository repository;
    private final AnimalClient animals;
    private final UserClient users;
    private final String internalKey;

    public MedicalRecordService(MedicalRecordRepository repository, AnimalClient animals,UserClient users,@Value("${internal.api.key}") String internalKey) {
        this.repository = repository;
        this.animals = animals;
        this.users=users;this.internalKey=internalKey;
    }

    // CREATE
    public MedicalRecord create(MedicalRecord medicalRecord,Long actorId,String role) {
        verifierRole(role);
        if (medicalRecord.getAnimalId() == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "animalId est obligatoire"
            );
        }
        verifierAnimal(medicalRecord.getAnimalId(),actorId,role);

        if (repository.existsByAnimalId(medicalRecord.getAnimalId())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Un dossier medical existe deja pour cet animal"
            );
        }

        medicalRecord.setId(null);
        return repository.save(medicalRecord);
    }

    // READ ALL
    public List<MedicalRecord> findAll(String role) {
        verifierRole(role);
        return repository.findAll();
    }

    // READ BY ID
    public MedicalRecord findById(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Dossier medical introuvable"
                ));
    }

    // READ BY ANIMAL ID
    public MedicalRecord findByAnimalId(Long animalId,Long actorId,String role) {
        try{
            var user=users.find(actorId,internalKey);
            if(user==null)throw new ResponseStatusException(HttpStatus.NOT_FOUND,"Utilisateur introuvable");
            if(!role.equals(user.role()))throw new ResponseStatusException(HttpStatus.FORBIDDEN,"Rôle JWT incohérent avec User Service");
            if("OWNER".equals(role)){var animal=animals.find(animalId,actorId,role);if(animal==null)throw new ResponseStatusException(HttpStatus.NOT_FOUND,"Animal introuvable");}
            else verifierRole(role);
        }catch(feign.FeignException.NotFound e){throw new ResponseStatusException(HttpStatus.NOT_FOUND,"Utilisateur introuvable",e);}
        catch(feign.FeignException e){throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,"User Service indisponible",e);}
        return repository.findByAnimalId(animalId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Aucun dossier pour cet animal"
                ));
    }

    // UPDATE
    public MedicalRecord update(Long id, MedicalRecord updatedRecord,Long actorId,String role) {
        verifierRole(role);
        MedicalRecord existing = findById(id);

        if (updatedRecord.getAnimalId() == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "animalId est obligatoire"
            );
        }
        if (!existing.getAnimalId().equals(updatedRecord.getAnimalId())) verifierAnimal(updatedRecord.getAnimalId(),actorId,role);

        if (!existing.getAnimalId().equals(updatedRecord.getAnimalId())
                && repository.existsByAnimalId(updatedRecord.getAnimalId())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Cet animal possede deja un dossier medical"
            );
        }

        existing.setAnimalId(updatedRecord.getAnimalId());
        existing.setAllergies(updatedRecord.getAllergies());
        existing.setMedicalHistory(updatedRecord.getMedicalHistory());
        existing.setNotes(updatedRecord.getNotes());

        return repository.save(existing);
    }

    // DELETE
    public void delete(Long id) {
        MedicalRecord existing = findById(id);
        repository.delete(existing);
    }

    private void verifierAnimal(Long animalId,Long actorId,String role) {
        try {
            if (animals.find(animalId,actorId,role) == null) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Animal introuvable");
        } catch (feign.FeignException.NotFound e) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Animal introuvable", e);
        } catch (feign.FeignException e) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Animal Service indisponible", e);
        }
    }
    private void verifierRole(String role){if(!"VET".equals(role)&&!"ADMIN".equals(role))throw new ResponseStatusException(HttpStatus.FORBIDDEN,"Vétérinaire ou administrateur requis");}
}
