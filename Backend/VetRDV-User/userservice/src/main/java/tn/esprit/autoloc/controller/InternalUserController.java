package tn.esprit.autoloc.controller;

import tn.esprit.autoloc.repository.UserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Map;

@RestController
@RequestMapping("/internal/users")
public class InternalUserController {

    private final UserRepository userRepository;

    @Value("${internal.api.key}")
    private String internalApiKey;

    public InternalUserController(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @GetMapping("/{id}/email")
    public Map<String, String> getUserEmail(
            @PathVariable("id") Long id,
            @RequestHeader(value = "X-Internal-API-Key",
                    required = false) String apiKey) {

        verifierCle(apiKey);

        // Recherche de l'utilisateur
        return userRepository.findById(id)
                .map(user -> Map.of("email", user.getEmail()))
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Utilisateur introuvable"));
    }

    @GetMapping("/{id}")
    public Map<String, Object> getUser(
            @PathVariable("id") Long id,
            @RequestHeader(value = "X-Internal-API-Key", required = false) String apiKey) {
        verifierCle(apiKey);
        return userRepository.findById(id)
                .map(user -> {
                    Map<String, Object> m = new java.util.LinkedHashMap<>();
                    m.put("id", user.getId()); m.put("email", user.getEmail());
                    m.put("role", user.getRole().name()); m.put("statut", user.getStatut());
                    m.put("nom", user.getNom()); m.put("prenom", user.getPrenom());
                    return m;
                })
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Utilisateur introuvable"));
    }

    private void verifierCle(String apiKey) {
        if (apiKey == null || internalApiKey.isBlank()
                || !MessageDigest.isEqual(internalApiKey.getBytes(StandardCharsets.UTF_8), apiKey.getBytes(StandardCharsets.UTF_8))) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Cle interne invalide");
        }
    }
}
