package tn.esprit.autoloc.vetservice.veterinarian;

import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import tn.esprit.autoloc.vetservice.client.UserClient;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import tn.esprit.autoloc.vetservice.clinic.ClinicRepository;
import tn.esprit.autoloc.vetservice.messaging.DomainEventPublisher;
import com.vetrdv.contracts.messaging.DomainEvent;
import java.util.List;

@RestController
@RequestMapping("/vets")
public class VeterinarianController {
    private final VeterinarianRepository vets;
    private final ClinicRepository clinics;
    private final UserClient users;
    private final String internalKey;
    private final DomainEventPublisher events;

    public VeterinarianController(VeterinarianRepository vets, ClinicRepository clinics, UserClient users,
                                  @Value("${internal.api.key}") String internalKey, DomainEventPublisher events) { this.vets = vets; this.clinics = clinics; this.users=users;this.internalKey=internalKey;this.events=events; }
    @GetMapping public List<Veterinarian> all(@RequestParam(required = false) String specialite) { return specialite == null ? vets.findAll() : vets.findBySpecialiteIgnoreCase(specialite); }
    @GetMapping("/{id}") public Veterinarian one(@PathVariable Long id) { return vets.findById(id).orElseThrow(() -> new RuntimeException("Veterinaire introuvable")); }
    @PostMapping @ResponseStatus(HttpStatus.CREATED) public Veterinarian create(@Valid @RequestBody VetRequest request) { var account = verifyVetAccount(request.userId());
        if (vets.existsByUserId(request.userId())) throw new ResponseStatusException(HttpStatus.CONFLICT, "Ce compte a déjà une fiche vétérinaire");
        Veterinarian vet = new Veterinarian(); copy(vet, request, account); Veterinarian saved = vets.save(vet);
        // Asynchrone : le compte VET lié est notifié par Notification Service
        events.publish("vet.created", new DomainEvent("VET", "CREATED", saved.getId(), saved.getUserId(), "Votre fiche vétérinaire " + saved.getNom() + " a été créée"));
        return saved; }
    @PutMapping("/{id}") public Veterinarian update(@PathVariable Long id, @Valid @RequestBody VetRequest request) { var account = verifyVetAccount(request.userId());
        if (vets.existsByUserIdAndIdNot(request.userId(), id)) throw new ResponseStatusException(HttpStatus.CONFLICT, "Ce compte a déjà une fiche vétérinaire");
        Veterinarian vet = one(id); copy(vet, request, account); Veterinarian saved = vets.save(vet);
        events.publish("vet.updated", new DomainEvent("VET", "UPDATED", saved.getId(), saved.getUserId(), "Votre fiche vétérinaire " + saved.getNom() + " a été modifiée"));
        return saved; }
    @DeleteMapping("/{id}") @ResponseStatus(HttpStatus.NO_CONTENT) public void delete(@PathVariable Long id) { vets.delete(one(id)); }
    /** Le nom de la fiche est pris automatiquement du compte utilisateur (prénom + nom). */
    private void copy(Veterinarian vet, VetRequest request, UserClient.UserDto account) {
        vet.setUserId(request.userId());
        String complet = ((account.prenom() == null ? "" : account.prenom()) + " " + (account.nom() == null ? "" : account.nom())).trim();
        vet.setNom(!complet.isEmpty() ? "Dr " + complet : request.nom() != null && !request.nom().isBlank() ? request.nom() : account.email());
        vet.setSpecialite(request.specialite() == null || request.specialite().isBlank() ? "Généraliste" : request.specialite());
        vet.setClinic(clinics.findById(request.clinicId()).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Clinique introuvable")));
    }
    private UserClient.UserDto verifyVetAccount(Long id) { try { var user=users.findChecked(id,internalKey);if(user==null)throw new ResponseStatusException(HttpStatus.NOT_FOUND,"Compte utilisateur du vétérinaire introuvable");if(!"VET".equals(user.role())||user.statut()!=null&&!"ACTIVE".equalsIgnoreCase(user.statut())&&!"ACTIF".equalsIgnoreCase(user.statut()))throw new ResponseStatusException(HttpStatus.FORBIDDEN,"Un compte VET actif est requis");return user;} catch(feign.FeignException e){throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,"User Service indisponible",e);} }

    /** Seuls le compte et la clinique sont obligatoires : le nom vient du compte, la spécialité est facultative. */
    public record VetRequest(@jakarta.validation.constraints.NotNull Long userId, String nom, String specialite, @jakarta.validation.constraints.NotNull Long clinicId) {}
}
