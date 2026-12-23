
package tn.esprit.autoloc.service;

import tn.esprit.autoloc.entity.User;
import tn.esprit.autoloc.repository.UserRepository;

import org.springframework.stereotype.Service;

import java.util.List;
import org.springframework.security.crypto.password.PasswordEncoder;

@Service
public class UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public UserService(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    // Ajouter un utilisateur
    public User ajouterUser(User user) {
        if(user.getEmail()==null||user.getEmail().isBlank()||user.getMotDePasse()==null||user.getMotDePasse().isBlank()||user.getRole()==null)
            throw new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.BAD_REQUEST,"Email, mot de passe et rôle obligatoires");
        if(userRepository.existsByEmail(user.getEmail()))throw new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.CONFLICT,"Email déjà utilisé");
        user.setMotDePasse(passwordEncoder.encode(user.getMotDePasse()));
        return userRepository.save(user);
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

        userRepository.findByEmail(userDetails.getEmail()).ifPresent(existing->{if(!existing.getId().equals(id))throw new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.CONFLICT,"Email déjà utilisé");});

        user.setEmail(userDetails.getEmail());
        if (userDetails.getMotDePasse() != null && !userDetails.getMotDePasse().isBlank()) {
            user.setMotDePasse(encoderSiNecessaire(userDetails.getMotDePasse()));
        }
        user.setRole(userDetails.getRole());
        user.setStatut(userDetails.getStatut());

        return userRepository.save(user);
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

    private String encoderSiNecessaire(String password) {
        return password.startsWith("$2") ? password : passwordEncoder.encode(password);
    }
}
