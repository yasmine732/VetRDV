
package tn.esprit.autoloc.controller;

import tn.esprit.autoloc.dto.UserRequest;
import tn.esprit.autoloc.dto.UserResponse;
import tn.esprit.autoloc.dto.LoginRequest;
import tn.esprit.autoloc.dto.LoginResponse;
import tn.esprit.autoloc.entity.User;
import tn.esprit.autoloc.entity.Role;
import tn.esprit.autoloc.service.UserService;
import tn.esprit.autoloc.security.JwtService;

import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import org.springframework.security.core.Authentication;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/users")
@CrossOrigin(origins = "*")
@SecurityRequirement(name = "bearerAuth")
public class UserController {

    private final UserService userService;
    private final JwtService jwtService;

    public UserController(UserService userService, JwtService jwtService) {
        this.userService = userService;
        this.jwtService = jwtService;
    }

    private UserResponse convertirEnResponse(User user) {
        return new UserResponse(user.getId(), user.getEmail(), user.getRole(), user.getStatut(),
                user.getNom(), user.getPrenom(), Boolean.TRUE.equals(user.getDemandeVet()));
    }

    @PostMapping
    public UserResponse ajouterUser(@RequestBody UserRequest request) {
        User user = new User();
        user.setEmail(request.getEmail());
        user.setMotDePasse(request.getMotDePasse());
        user.setRole(Role.OWNER);
        user.setStatut("ACTIVE");
        user.setNom(request.getNom());
        user.setPrenom(request.getPrenom());
        // Un vétérinaire qui s'inscrit seul reste OWNER : l'admin voit sa demande et la valide.
        user.setDemandeVet(Boolean.TRUE.equals(request.getDemandeVet()));
        return convertirEnResponse(userService.ajouterUser(user));
    }

    @PostMapping("/admin")
    public UserResponse ajouterUserAdmin(@RequestBody UserRequest request) {
        User user=new User();user.setEmail(request.getEmail());user.setMotDePasse(request.getMotDePasse());
        user.setRole(request.getRole());user.setStatut(request.getStatut());
        user.setNom(request.getNom());user.setPrenom(request.getPrenom());user.setDemandeVet(false);
        return convertirEnResponse(userService.ajouterUser(user));
    }

    @GetMapping
    public List<UserResponse> afficherUsers(Authentication authentication) {
        requireAdmin(authentication);
        return userService.afficherUsers()
                .stream()
                .map(this::convertirEnResponse)
                .toList();
    }

    /** Annuaire : id, nom, prénom et rôle de chaque compte, pour afficher des noms à la place des ids (sans email). */
    @GetMapping("/annuaire")
    public List<java.util.Map<String, Object>> annuaire() {
        return userService.afficherUsers().stream().map(u -> {
            java.util.Map<String, Object> m = new java.util.LinkedHashMap<>();
            m.put("id", u.getId()); m.put("nom", u.getNom()); m.put("prenom", u.getPrenom()); m.put("role", u.getRole().name());
            return m;
        }).toList();
    }

    @GetMapping("/{id}")
    public UserResponse afficherUser(@PathVariable Long id,Authentication authentication) {
        User user=userService.afficherUser(id);
        if(!isAdmin(authentication)&&!user.getEmail().equals(authentication.getName()))throw new ResponseStatusException(HttpStatus.FORBIDDEN,"Accès interdit à ce compte utilisateur");
        return convertirEnResponse(user);
    }

    @PutMapping("/{id}")
    public UserResponse modifierUser(
            @PathVariable Long id,
            @RequestBody UserRequest request,Authentication authentication) {

        requireAdmin(authentication);

        User user = new User();
        user.setEmail(request.getEmail());
        user.setMotDePasse(request.getMotDePasse());
        user.setRole(request.getRole());
        user.setStatut(request.getStatut());
        user.setNom(request.getNom());
        user.setPrenom(request.getPrenom());
        user.setDemandeVet(request.getDemandeVet());

        return convertirEnResponse(userService.modifierUser(id, user));
    }

    @DeleteMapping("/{id}")
    public String supprimerUser(@PathVariable Long id,Authentication authentication) {
        requireAdmin(authentication);
        userService.supprimerUser(id);
        return "Utilisateur supprimé avec succès";
    }

    @PostMapping("/login")
    public LoginResponse login(@RequestBody LoginRequest request) {
        User user = userService.login(
                request.getEmail(),
                request.getMotDePasse()
        );

        String token = jwtService.genererToken(user);

        return new LoginResponse(token, user.getId(), user.getEmail(), user.getRole(), user.getStatut(),
                user.getNom(), user.getPrenom());
    }

    private boolean isAdmin(Authentication authentication){return authentication!=null&&authentication.getAuthorities().stream().anyMatch(a->"ROLE_ADMIN".equals(a.getAuthority()));}
    private void requireAdmin(Authentication authentication){if(!isAdmin(authentication))throw new ResponseStatusException(HttpStatus.FORBIDDEN,"Administrateur requis");}
}
