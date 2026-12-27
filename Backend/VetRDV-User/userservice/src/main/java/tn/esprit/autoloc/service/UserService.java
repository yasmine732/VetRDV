
package tn.esprit.autoloc.service;

import tn.esprit.autoloc.entity.User;
import tn.esprit.autoloc.repository.UserRepository;
import tn.esprit.autoloc.messaging.DomainEventPublisher;
import com.vetrdv.contracts.messaging.DomainEvent;

import org.springframework.stereotype.Service;

import java.util.List;
import org.springframework.security.crypto.password.PasswordEncoder;

@Service
public class UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final DomainEventPublisher events;

    public UserService(UserRepository userRepository, PasswordEncoder passwordEncoder, DomainEventPublisher events) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.events = events;
    }

    // Ajouter un utilisateur
    public User ajouterUser(User user) {
        if(user.getEmail()==null||user.getEmail().isBlank()||user.getMotDePasse()==null||user.getMotDePasse().isBlank()||user.getRole()==null)
            throw new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.BAD_REQUEST,"Email, mot de passe et rôle obligatoires");
        if(userRepository.existsByEmail(user.getEmail()))throw new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.CONFLICT,"Email déjà utilisé");
        user.setMotDePasse(passwordEncoder.encode(user.getMotDePasse()));
        User saved = userRepository.save(user);
        // Asynchrone : Notification Service enverra un message de bienvenue
        events.publish("user.created", new DomainEvent("USER", "CREATED", saved.getId(), saved.getId(),
                "Bienvenue sur VetRDV" + (saved.getPrenom() != null ? ", " + saved.getPrenom() : "") + " : votre compte a été créé."));
        // Demande « Je suis vétérinaire » : chaque administrateur reçoit une notification (asynchrone).
        if (Boolean.TRUE.equals(saved.getDemandeVet())) {
            String qui = nomComplet(saved);
            for (User admin : userRepository.findByRole(tn.esprit.autoloc.entity.Role.ADMIN)) {
                events.publish("user.vet_request", new DomainEvent("USER", "VET_REQUEST", saved.getId(), admin.getId(),
                        qui + " demande un compte vétérinaire. Acceptez ou refusez dans « Comptes »."));
            }
        }
        return saved;
    }

    // Afficher tous les utilisateurs
    public List<User> afficherUsers() {
        return userRepository.findAll();
    }

    // Afficher un utilisateur par ID
    public User afficherUser(Long id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.NOT_FOUND,"Utilisateur introuvable"));
    }

    // Modifier un utilisateur
    public User modifierUser(Long id, User userDetails) {
        User user = afficherUser(id);
        boolean avaitDemande = Boolean.TRUE.equals(user.getDemandeVet());
        tn.esprit.autoloc.entity.Role ancienRole = user.getRole();

        userRepository.findByEmail(userDetails.getEmail()).ifPresent(existing->{if(!existing.getId().equals(id))throw new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.CONFLICT,"Email déjà utilisé");});

        user.setEmail(userDetails.getEmail());
        if (userDetails.getMotDePasse() != null && !userDetails.getMotDePasse().isBlank()) {
            user.setMotDePasse(encoderSiNecessaire(userDetails.getMotDePasse()));
        }
        user.setRole(userDetails.getRole());
        user.setStatut(userDetails.getStatut());
        if (userDetails.getNom() != null) user.setNom(userDetails.getNom());
        if (userDetails.getPrenom() != null) user.setPrenom(userDetails.getPrenom());
        // La demande vétérinaire est traitée dès que le compte devient VET.
        if (user.getRole() == tn.esprit.autoloc.entity.Role.VET) user.setDemandeVet(false);
        else if (userDetails.getDemandeVet() != null) user.setDemandeVet(userDetails.getDemandeVet());

        User saved = userRepository.save(user);
        if (avaitDemande && saved.getRole() == tn.esprit.autoloc.entity.Role.VET && ancienRole != tn.esprit.autoloc.entity.Role.VET) {
            events.publish("user.vet_accepted", new DomainEvent("USER", "VET_ACCEPTED", saved.getId(), saved.getId(),
                    "Votre demande est acceptée : vous êtes maintenant vétérinaire. Reconnectez-vous, puis créez votre fiche dans « Vétérinaires »."));
        } else if (avaitDemande && !Boolean.TRUE.equals(saved.getDemandeVet()) && saved.getRole() != tn.esprit.autoloc.entity.Role.VET) {
            events.publish("user.vet_refused", new DomainEvent("USER", "VET_REFUSED", saved.getId(), saved.getId(),
                    "Votre demande de compte vétérinaire a été refusée par l'administrateur. Votre compte propriétaire reste actif."));
        } else {
            events.publish("user.updated", new DomainEvent("USER", "UPDATED", saved.getId(), saved.getId(),
                    "Les informations de votre compte ont été modifiées."));
        }
        return saved;
    }

    // Supprimer un utilisateur
    public void supprimerUser(Long id) {
        User user = afficherUser(id);
        userRepository.delete(user);
    }

    // Login : vérifier email et mot de passe
    public User login(String email, String motDePasse) {

        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.UNAUTHORIZED,"Email ou mot de passe incorrect"));

        if(user.getStatut()!=null&&!"ACTIVE".equalsIgnoreCase(user.getStatut())&&!"ACTIF".equalsIgnoreCase(user.getStatut()))throw new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.FORBIDDEN,"Compte inactif");

        String stored = user.getMotDePasse();
        boolean bcrypt = stored != null && stored.startsWith("$2");
        boolean valid = bcrypt ? passwordEncoder.matches(motDePasse, stored) : java.util.Objects.equals(stored, motDePasse);
        if (!valid) {
            throw new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.UNAUTHORIZED,"Email ou mot de passe incorrect");
        }

        // Migration progressive des anciens mots de passe en clair lors du premier login.
        if (!bcrypt) {
            user.setMotDePasse(passwordEncoder.encode(motDePasse));
            userRepository.save(user);
        }

        return user;
    }

    private static String nomComplet(User u) {
        String n = ((u.getPrenom() == null ? "" : u.getPrenom()) + " " + (u.getNom() == null ? "" : u.getNom())).trim();
        return n.isEmpty() ? u.getEmail() : n;
    }

    private String encoderSiNecessaire(String password) {
        return password.startsWith("$2") ? password : passwordEncoder.encode(password);
    }
}
