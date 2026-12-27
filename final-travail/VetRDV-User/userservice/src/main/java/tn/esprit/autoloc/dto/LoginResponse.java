package tn.esprit.autoloc.dto;

import tn.esprit.autoloc.entity.Role;

public record LoginResponse(
        String token,
        Long id,
        String email,
        Role role,
        String statut,
        String nom,
        String prenom
) {
}
