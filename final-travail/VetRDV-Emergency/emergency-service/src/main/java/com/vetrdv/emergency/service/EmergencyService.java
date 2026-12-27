package com.vetrdv.emergency.service;

import com.vetrdv.emergency.client.*;
import com.vetrdv.emergency.dto.*;
import com.vetrdv.emergency.entity.Emergency;
import com.vetrdv.contracts.messaging.EmergencyEvent;
import com.vetrdv.emergency.model.*;
import com.vetrdv.emergency.repository.EmergencyRepository;
import feign.FeignException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class EmergencyService {
    private static final Logger log=LoggerFactory.getLogger(EmergencyService.class);
    private final EmergencyRepository repository; private final UserClient users; private final AnimalClient animals;
    private final VetClient vets; private final AppointmentClient appointments; private final MedicalRecordClient medicalRecords;
    private final RabbitTemplate rabbit; private final String internalKey; private final String exchange;
    public EmergencyService(EmergencyRepository repository,UserClient users,AnimalClient animals,VetClient vets,
            AppointmentClient appointments,MedicalRecordClient medicalRecords,RabbitTemplate rabbit,
            @Value("${internal.api.key}") String internalKey,@Value("${vetrdv.rabbitmq.exchange}") String exchange){
        this.repository=repository;this.users=users;this.animals=animals;this.vets=vets;this.appointments=appointments;
        this.medicalRecords=medicalRecords;this.rabbit=rabbit;this.internalKey=internalKey;this.exchange=exchange;
    }
    public Emergency create(CreateEmergencyRequest request){
        var owner=user(request.ownerId());
        if(owner==null)throw new ResponseStatusException(HttpStatus.NOT_FOUND,"Propriétaire introuvable");
        if(!"OWNER".equals(owner.role())||!active(owner.statut()))throw new ResponseStatusException(HttpStatus.FORBIDDEN,"Un propriétaire actif est requis");
        var animal=remote(()->animals.findById(request.animalId(),request.ownerId(),"OWNER"),"Animal Service");
        if(animal==null)throw new ResponseStatusException(HttpStatus.NOT_FOUND,"Animal introuvable");
        if(animal.ownerId()!=null&&!animal.ownerId().equals(request.ownerId()))throw new ResponseStatusException(HttpStatus.FORBIDDEN,"L'animal n'appartient pas au propriétaire");
        Emergency e=new Emergency();e.setOwnerId(request.ownerId());e.setAnimalId(request.animalId());e.setDescription(request.description().trim());
        e.setSymptoms(request.symptoms());e.setLocation(request.location());e.setPriority(EmergencyPriority.MEDIUM);e.setStatus(EmergencyStatus.PENDING);
        Emergency saved=repository.save(e);
        publish(saved,"DECLARED");return saved;
    }
    public List<Emergency> findAll(Long ownerId,Long vetId,EmergencyStatus status,EmergencyPriority priority,Long actorId,String actorRole){
        if("OWNER".equals(actorRole)) ownerId=actorId;
        // Tous les vétérinaires voient les urgences en attente non affectées, pour pouvoir les prendre en charge.
        if("VET".equals(actorRole)&&vetId==null&&status==EmergencyStatus.PENDING)
            return repository.findAll().stream().filter(e->e.getStatus()==EmergencyStatus.PENDING&&e.getVetId()==null).toList();
        if("VET".equals(actorRole)) {
            if(vetId==null)throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"vetId est requis pour un vétérinaire");
            var vet=remote(()->vets.findVet(vetId),"Vet Service");
            if(vet==null)throw new ResponseStatusException(HttpStatus.NOT_FOUND,"Vétérinaire introuvable");
            if(!java.util.Objects.equals(vet.userId(),actorId))throw new ResponseStatusException(HttpStatus.FORBIDDEN,"Ce vétérinaire n'est pas associé à votre compte");
        }
        Long filterOwnerId=ownerId;
        return repository.findAll().stream().filter(e->filterOwnerId==null||filterOwnerId.equals(e.getOwnerId()))
            .filter(e->vetId==null||vetId.equals(e.getVetId())).filter(e->status==null||status==e.getStatus())
            .filter(e->priority==null||priority==e.getPriority()).toList();
    }
    public Emergency get(Long id){return repository.findById(id).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"Urgence introuvable"));}
    public Emergency update(Long id,CreateEmergencyRequest request){Emergency e=get(id);if(e.getStatus()!=EmergencyStatus.PENDING)throw conflict("Seule une urgence en attente peut être modifiée");
        if(!e.getOwnerId().equals(request.ownerId())||!e.getAnimalId().equals(request.animalId()))throw conflict("Les références ownerId/animalId sont immuables");
        e.setDescription(request.description().trim());e.setSymptoms(request.symptoms());e.setLocation(request.location());return repository.save(e);}
    public Emergency assign(Long id,AssignEmergencyRequest request,Long actorId,String actorRole){
        Emergency e=get(id);
        var vet=remote(()->vets.findVet(request.vetId()),"Vet Service");
        if(vet==null)throw new ResponseStatusException(HttpStatus.NOT_FOUND,"Vétérinaire introuvable");
        if(!"ADMIN".equals(actorRole)&&!java.util.Objects.equals(vet.userId(),actorId))throw new ResponseStatusException(HttpStatus.FORBIDDEN,"Seul le vétérinaire assigné ou un administrateur peut effectuer l'affectation");
        return assign(e,request.vetId(),request.slotId());
    }
    private Emergency assign(Emergency e,Long vetId,Long slotId){
        if(e.getStatus()!=EmergencyStatus.PENDING)throw conflict("Seule une urgence en attente peut être affectée");
        var vet=remote(()->vets.findVet(vetId),"Vet Service");if(vet==null)throw new ResponseStatusException(HttpStatus.NOT_FOUND,"Vétérinaire introuvable");
        var vetUser=user(vet.userId());if(!"VET".equals(vetUser.role())||!active(vetUser.statut()))throw new ResponseStatusException(HttpStatus.FORBIDDEN,"Compte vétérinaire inactif ou rôle incorrect");
        if(slotId!=null){var slots=remote(()->vets.findSlots(vetId),"Vet Service");var slot=slots.stream().filter(s->slotId.equals(s.id())).findFirst().orElseThrow(()->conflict("Créneau introuvable pour ce vétérinaire"));if(slot.statut()!=null&&!"LIBRE".equalsIgnoreCase(slot.statut()))throw conflict("Créneau indisponible");
            try{var appointment=appointments.create(new AppointmentClient.AppointmentRequest(e.getOwnerId(),e.getAnimalId(),vetId,slotId,null,"Urgence vétérinaire"),e.getOwnerId(),"OWNER");e.setAppointmentId(appointment.id());}catch(RuntimeException failure){throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,"Impossible de réserver le créneau; urgence conservée sans affectation",failure);}}
        String message="prise en charge par "+vet.nom();
        if(slotId==null){
            // Le vétérinaire qui prend l'urgence donne automatiquement son premier rendez-vous libre.
            String dateHeure=premiereHeureLibre(vetId);
            if(dateHeure==null)throw conflict("Aucune heure libre dans les 14 prochains jours pour ce vétérinaire");
            String motif=("Urgence : "+e.getDescription());if(motif.length()>255)motif=motif.substring(0,255);
            try{
                var appointment=appointments.create(new AppointmentClient.AppointmentRequest(e.getOwnerId(),e.getAnimalId(),vetId,null,dateHeure,motif),e.getOwnerId(),"OWNER");
                e.setAppointmentId(appointment.id());
                try{appointments.status(appointment.id(),java.util.Map.of("statut","CONFIRMED"),vet.userId(),"VET");}catch(RuntimeException ignored){log.warn("Rendez-vous d'urgence {} créé mais non confirmé",appointment.id());}
            }catch(ResponseStatusException ex){throw ex;}catch(RuntimeException failure){throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,"Impossible de réserver le rendez-vous d'urgence; urgence conservée sans affectation",failure);}
            var quand=java.time.LocalDateTime.parse(dateHeure);
            message+=" — rendez-vous le "+quand.format(java.time.format.DateTimeFormatter.ofPattern("dd/MM 'à' HH:mm"));
        }
        e.setVetId(vetId);e.setStatus(EmergencyStatus.ASSIGNED);e.setAssignedAt(LocalDateTime.now());Emergency saved=repository.save(e);publish(saved,"ASSIGNED",message);return saved;
    }
    public Emergency status(Long id,EmergencyStatus status){Emergency e=get(id);boolean allowed=switch(e.getStatus()){
        case PENDING->status==EmergencyStatus.CANCELLED;case ASSIGNED->status==EmergencyStatus.IN_PROGRESS||status==EmergencyStatus.CANCELLED;
        case IN_PROGRESS->status==EmergencyStatus.RESOLVED||status==EmergencyStatus.CANCELLED;case RESOLVED,CANCELLED->false;};
        if(!allowed)throw conflict("Transition d'urgence interdite: "+e.getStatus()+" -> "+status);
        e.setStatus(status);if(status==EmergencyStatus.RESOLVED)e.setResolvedAt(LocalDateTime.now());Emergency saved=repository.save(e);if(status!=EmergencyStatus.IN_PROGRESS)publish(saved,status.name());return saved;}
    public Emergency cancel(Long id){return status(id,EmergencyStatus.CANCELLED);}
    public Emergency validatePriority(Long id,EmergencyPriority priority,Long actorId,String role){Emergency e=get(id);assertVetOrAdmin(e,actorId,role);if(e.getStatus()==EmergencyStatus.RESOLVED||e.getStatus()==EmergencyStatus.CANCELLED)throw conflict("La priorité d'une urgence terminée ne peut plus être modifiée");e.setPriority(priority);return repository.save(e);}
    public MedicalRecordClient.MedicalRecordDto medicalHistory(Long id){Emergency e=get(id);if(e.getVetId()==null)throw conflict("Urgence non affectée");var vet=remote(()->vets.findVet(e.getVetId()),"Vet Service");if(vet==null)throw new ResponseStatusException(HttpStatus.NOT_FOUND,"Vétérinaire introuvable");return remote(()->medicalRecords.findByAnimal(e.getAnimalId(),vet.userId(),"VET"),"MedicalRecord Service");}
    public void assertReadable(Emergency e,Long actorId,String role){
        if("ADMIN".equals(role))return;
        if("OWNER".equals(role)&&java.util.Objects.equals(e.getOwnerId(),actorId))return;
        if("VET".equals(role)&&e.getVetId()!=null){var vet=remote(()->vets.findVet(e.getVetId()),"Vet Service");if(vet!=null&&java.util.Objects.equals(vet.userId(),actorId))return;}
        throw new ResponseStatusException(HttpStatus.FORBIDDEN,"Accès interdit à cette urgence");
    }
    public void assertOwner(Emergency e,Long actorId,String role){if(!"ADMIN".equals(role)&&(!"OWNER".equals(role)||!java.util.Objects.equals(e.getOwnerId(),actorId)))throw new ResponseStatusException(HttpStatus.FORBIDDEN,"Seul le propriétaire concerné peut modifier ou annuler cette urgence");}
    public void assertVetOrAdmin(Emergency e,Long actorId,String role){if("ADMIN".equals(role))return;if(!"VET".equals(role)||e.getVetId()==null)throw new ResponseStatusException(HttpStatus.FORBIDDEN,"Vétérinaire affecté ou administrateur requis");var vet=remote(()->vets.findVet(e.getVetId()),"Vet Service");if(vet==null||!java.util.Objects.equals(vet.userId(),actorId))throw new ResponseStatusException(HttpStatus.FORBIDDEN,"Cette urgence est affectée à un autre vétérinaire");}
    private UserClient.UserDto user(Long id){return remote(()->users.findById(id,internalKey),"User Service");}
    private boolean active(String status){return status==null||"ACTIVE".equalsIgnoreCase(status)||"ACTIF".equalsIgnoreCase(status);}
    /** Premier créneau libre du vétérinaire, à partir de maintenant, sur 14 jours (null si aucun). */
    private String premiereHeureLibre(Long vetId){
        var jour=java.time.LocalDate.now(java.time.ZoneId.of("Africa/Tunis"));
        for(int i=0;i<14;i++,jour=jour.plusDays(1)){
            final String date=jour.toString();
            List<AppointmentClient.TimeSlotDto> heures=remote(()->appointments.availability(vetId,date),"Appointment Service");
            if(heures==null)continue;
            for(var h:heures)if(h.disponible())return h.dateHeure();
        }
        return null;
    }
    private void publish(Emergency e,String type,String texte){try{rabbit.convertAndSend(exchange,"emergency."+type.toLowerCase(),new EmergencyEvent(e.getId(),e.getOwnerId(),type,texte));}catch(RuntimeException ex){log.warn("RabbitMQ indisponible; événement {} de l'urgence {} non publié",type,e.getId());}}
    private void publish(Emergency e,String type){try{rabbit.convertAndSend(exchange,"emergency."+type.toLowerCase(),new EmergencyEvent(e.getId(),e.getOwnerId(),type,e.getDescription()));}catch(RuntimeException ex){log.warn("RabbitMQ indisponible; événement {} de l'urgence {} non publié",type,e.getId());}}
    private <T>T remote(java.util.concurrent.Callable<T> call,String service){try{return call.call();}catch(FeignException.NotFound ex){return null;}catch(feign.codec.DecodeException ex){throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,service+" a renvoyé une réponse illisible",ex);}catch(Exception ex){throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,service+" indisponible",ex);}}
    private ResponseStatusException conflict(String message){return new ResponseStatusException(HttpStatus.CONFLICT,message);}
}
