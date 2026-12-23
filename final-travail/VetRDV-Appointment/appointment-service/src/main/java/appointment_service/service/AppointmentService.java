package appointment_service.service;

import appointment_service.client.AnimalClient;
import appointment_service.client.AnimalDto;
import appointment_service.client.SlotDto;
import appointment_service.client.VetClient;
import appointment_service.client.UserClient;
import feign.FeignException;
import appointment_service.dto.AppointmentRequest;
import appointment_service.dto.AppointmentResponse;
import appointment_service.entity.Appointment;
import appointment_service.entity.SequenceCounter;
import appointment_service.enums.Role;
import appointment_service.enums.Statut;
import appointment_service.event.AppointmentCancelledEvent;
import appointment_service.event.AppointmentConfirmedEvent;
import appointment_service.exception.ConflictException;
import appointment_service.exception.ForbiddenException;
import appointment_service.exception.ResourceNotFoundException;
import appointment_service.repository.AppointmentRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.data.mongodb.core.FindAndModifyOptions;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Locale;

/**
 * Logique métier des rendez-vous : création, consultation, annulation et changement de statut.
 * Le controller ne fait qu'appeler ces méthodes.
 */
@Service
public class AppointmentService {

    private final AppointmentRepository appointmentRepository;
    private final ApplicationEventPublisher eventPublisher;
    private final AnimalClient animalClient;
    private final VetClient vetClient;
    private final boolean integrationEnabled;
    private final MongoTemplate mongoTemplate;
    private final UserClient userClient;
    private final String internalApiKey;

    // Injection de dépendances par constructeur
    public AppointmentService(AppointmentRepository appointmentRepository,
                              ApplicationEventPublisher eventPublisher,
                              AnimalClient animalClient,
                              VetClient vetClient,
                              MongoTemplate mongoTemplate,
                              UserClient userClient,
                              @Value("${internal.api.key}") String internalApiKey,
                              @Value("${vetrdv.integration.enabled:true}") boolean integrationEnabled) {
        this.appointmentRepository = appointmentRepository;
        this.eventPublisher = eventPublisher;
        this.animalClient = animalClient;
        this.vetClient = vetClient;
        this.mongoTemplate = mongoTemplate;
        this.userClient = userClient;
        this.internalApiKey = internalApiKey;
        this.integrationEnabled = integrationEnabled;
    }

    /**
     * Crée un rendez-vous avec le statut PENDING.
     * Avant d'enregistrer, vérifie auprès des autres microservices (via Eureka) :
     * l'animal existe et appartient au propriétaire (Animal Service),
     * le vétérinaire existe et le créneau est à lui et libre (Vet Service).
     * 404 / 409 si une vérification échoue, 503 si un service ne répond pas,
     * 409 si le créneau est déjà occupé par un rendez-vous non annulé.
     */
    public AppointmentResponse create(AppointmentRequest request,Long authenticatedUserId) {
        if (!java.util.Objects.equals(request.ownerId(), authenticatedUserId)) throw new ForbiddenException("ownerId doit correspondre à l'utilisateur authentifié");
        if (integrationEnabled) {
            verifierProprietaire(request.ownerId());
            verifierAnimal(request.animalId(), request.ownerId());
            verifierCreneau(request.vetId(), request.slotId());
        }

        if (appointmentRepository.existsBySlotIdAndStatutNot(request.slotId(), Statut.CANCELLED)) {
            throw new ConflictException("Le créneau " + request.slotId() + " est déjà réservé");
        }

        Appointment appointment = new Appointment();
        appointment.setOwnerId(request.ownerId());
        appointment.setAnimalId(request.animalId());
        appointment.setVetId(request.vetId());
        appointment.setSlotId(request.slotId());
        appointment.setMotif(request.motif().trim());
        appointment.setStatut(Statut.PENDING);
        appointment.setId(nextId());
        appointment.setReservedSlotId(request.slotId());

        try {
            return AppointmentResponse.fromEntity(appointmentRepository.insert(appointment));
        } catch (DuplicateKeyException exception) {
            throw new ConflictException("Le créneau " + request.slotId() + " est déjà réservé");
        }
    }

    public AppointmentResponse getById(Long id,String role,Long actorId) {
        Appointment appointment=findOrThrow(id);verifierLecture(appointment,role,actorId);
        return AppointmentResponse.fromEntity(appointment);
    }

    public List<AppointmentResponse> getByVetId(Long vetId,Long actorId,String role) {
        if("VET".equals(role))verifierVeterinaire(vetId,actorId);
        return appointmentRepository.findByVetIdOrderByIdAsc(vetId).stream()
                .map(AppointmentResponse::fromEntity)
                .toList();
    }

    public List<AppointmentResponse> getByOwnerId(Long ownerId) {
        return appointmentRepository.findByOwnerIdOrderByIdAsc(ownerId).stream().map(AppointmentResponse::fromEntity).toList();
    }

    private void verifierLecture(Appointment appointment,String role,Long actorId){
        if("ADMIN".equals(role)||"OWNER".equals(role)&&java.util.Objects.equals(appointment.getOwnerId(),actorId))return;
        if("VET".equals(role)){verifierVeterinaire(appointment.getVetId(),actorId);return;}
        throw new ForbiddenException("Accès interdit à ce rendez-vous");
    }
    private void verifierVeterinaire(Long vetId,Long actorId){try{VetClient.VetDto vet=vetClient.findVet(vetId);if(vet==null||!java.util.Objects.equals(vet.userId(),actorId))throw new ForbiddenException("Ce rendez-vous n'est pas affecté à votre compte vétérinaire");}catch(feign.codec.DecodeException e){throw new appointment_service.exception.BadGatewayException("Réponse illisible de Vet Service");}catch(FeignException e){throw new appointment_service.exception.ServiceUnavailableException("Vet Service indisponible pour vérifier l'accès");}}

    /**
     * Annulation logique : le statut passe à CANCELLED, la ligne reste en base.
     * 409 si le rendez-vous est déjà annulé ou déjà terminé.
     */
    public AppointmentResponse cancel(Long id,String roleHeader,Long actorId) {
        Appointment appointment = findOrThrow(id);
        verifierAutorisation(appointment,roleHeader,actorId,Statut.CANCELLED);
        Statut actuel = appointment.getStatut();

        if (actuel == Statut.CANCELLED) {
            throw new ConflictException("Le rendez-vous " + id + " est déjà annulé");
        }
        if (actuel == Statut.DONE) {
            throw new ConflictException("Le rendez-vous " + id + " est déjà terminé et ne peut plus être annulé");
        }

        return applyStatus(appointment, Statut.CANCELLED);
    }

    /**
     * Change le statut en respectant le cycle de vie (voir {@link Statut#peutPasserA}).
     *
     * @param roleHeader valeur de l'en-tête X-User-Role (peut être null tant que l'API Gateway n'existe pas).
     *                   Un OWNER peut seulement annuler ; VET et ADMIN peuvent tout faire. Sinon 403.
     */
    public AppointmentResponse updateStatus(Long id, Statut nouveauStatut, String roleHeader,Long actorId) {
        Appointment appointment = findOrThrow(id);
        verifierAutorisation(appointment,roleHeader,actorId,nouveauStatut);
        Statut actuel = appointment.getStatut();

        if (!actuel.peutPasserA(nouveauStatut)) {
            String raison = actuel.estFinal()
                    ? "le statut " + actuel + " est final"
                    : "transition " + actuel + " -> " + nouveauStatut + " non autorisée";
            throw new ConflictException("Impossible de modifier le rendez-vous " + id + " : " + raison);
        }

        return applyStatus(appointment, nouveauStatut);
    }

    private AppointmentResponse applyStatus(Appointment appointment, Statut nouveauStatut) {
        appointment.setStatut(nouveauStatut);
        appointment.setReservedSlotId(nouveauStatut == Statut.CANCELLED ? null : appointment.getSlotId());
        Appointment saved = appointmentRepository.save(appointment);

        if (nouveauStatut == Statut.CONFIRMED) {
            eventPublisher.publishEvent(new AppointmentConfirmedEvent(
                    saved.getId(), saved.getOwnerId(), saved.getAnimalId(), saved.getVetId(), saved.getSlotId()));
        } else if (nouveauStatut == Statut.CANCELLED) {
            eventPublisher.publishEvent(new AppointmentCancelledEvent(
                    saved.getId(), saved.getOwnerId(), saved.getAnimalId(), saved.getVetId(), saved.getSlotId()));
        }

        return AppointmentResponse.fromEntity(saved);
    }

    private void verifierAutorisation(Appointment appointment,String roleHeader,Long actorId,Statut nouveauStatut) {
        if(roleHeader==null||roleHeader.isBlank())throw new ForbiddenException("Authentification requise");
        Role role;
        try {
            role = Role.valueOf(roleHeader.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            throw new ForbiddenException("Rôle inconnu : " + roleHeader);
        }

        if(role==Role.ADMIN)return;
        if (role == Role.OWNER && nouveauStatut == Statut.CANCELLED && java.util.Objects.equals(appointment.getOwnerId(),actorId)) return;
        if(role==Role.VET){
            try{
                VetClient.VetDto vet=vetClient.findVet(appointment.getVetId());
                UserClient.UserDto user=vet==null?null:userClient.findUserChecked(actorId,internalApiKey);
                if(vet!=null&&java.util.Objects.equals(vet.userId(),actorId)&&user!=null&&"VET".equals(user.role())&&(user.statut()==null||"ACTIVE".equalsIgnoreCase(user.statut())||"ACTIF".equalsIgnoreCase(user.statut())))return;
            }catch(feign.codec.DecodeException e){throw new appointment_service.exception.BadGatewayException("Réponse illisible de Vet/User Service");}catch(FeignException e){throw new appointment_service.exception.ServiceUnavailableException("Vet/User Service est indisponible pour vérifier l'autorisation");}
        }
        if (role == Role.OWNER) {
            throw new ForbiddenException("Un propriétaire (OWNER) peut seulement annuler un rendez-vous");
        }
        throw new ForbiddenException("Utilisateur non autorisé à modifier ce rendez-vous");
    }

    /** Animal Service : l'animal doit exister et appartenir au propriétaire du rendez-vous. */
    private void verifierAnimal(Long animalId, Long ownerId) {
        AnimalDto animal = animalClient.findAnimalChecked(animalId,ownerId);
        if (animal == null) {
            throw new ResourceNotFoundException("Animal introuvable avec l'id " + animalId + " (Animal Service)");
        }
        if (animal.ownerId() != null && !animal.ownerId().equals(ownerId)) {
            throw new ConflictException("L'animal " + animalId + " n'appartient pas au propriétaire " + ownerId);
        }
    }

    private void verifierProprietaire(Long ownerId) {
        try {
            UserClient.UserDto user = userClient.findUserChecked(ownerId, internalApiKey);
            if (user == null) throw new ResourceNotFoundException("Propriétaire introuvable avec l'id " + ownerId);
            if (!"OWNER".equals(user.role()) || (user.statut() != null && !"ACTIVE".equalsIgnoreCase(user.statut())
                    && !"ACTIF".equalsIgnoreCase(user.statut()))) {
                throw new ForbiddenException("Un compte OWNER actif est requis pour réserver");
            }
        } catch (feign.codec.DecodeException exception) {
            throw new appointment_service.exception.BadGatewayException("Réponse illisible de User Service pour le propriétaire " + ownerId);
        } catch (FeignException exception) {
            throw new appointment_service.exception.ServiceUnavailableException("User Service est indisponible : impossible de vérifier le propriétaire");
        }
    }

    /** Vet Service : le vétérinaire doit exister, et le créneau doit être à lui et LIBRE. */
    private void verifierCreneau(Long vetId, Long slotId) {
        List<SlotDto> creneaux = vetClient.findSlotsOfVet(vetId);
        if (creneaux == null) {
            throw new ResourceNotFoundException("Vétérinaire introuvable avec l'id " + vetId + " (Vet Service)");
        }
        SlotDto creneau = creneaux.stream()
                .filter(s -> slotId.equals(s.id()))
                .findFirst()
                .orElseThrow(() -> new ConflictException(
                        "Le créneau " + slotId + " n'appartient pas au vétérinaire " + vetId));
        if (creneau.statut() != null && !"LIBRE".equalsIgnoreCase(creneau.statut())) {
            throw new ConflictException("Le créneau " + slotId + " n'est pas disponible (statut " + creneau.statut() + ")");
        }
    }

    private Appointment findOrThrow(Long id) {
        return appointmentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Rendez-vous introuvable avec l'id " + id));
    }

    private Long nextId() {
        Query query = Query.query(Criteria.where("_id").is("appointments"));
        Update update = new Update().inc("sequence", 1);
        try {
            SequenceCounter counter = mongoTemplate.findAndModify(query, update,
                    FindAndModifyOptions.options().upsert(true).returnNew(true), SequenceCounter.class);
            return counter.getSequence();
        } catch (DuplicateKeyException firstInsertRace) {
            SequenceCounter counter = mongoTemplate.findAndModify(query, update,
                    FindAndModifyOptions.options().returnNew(true), SequenceCounter.class);
            if (counter == null) throw firstInsertRace;
            return counter.getSequence();
        }
    }
}
