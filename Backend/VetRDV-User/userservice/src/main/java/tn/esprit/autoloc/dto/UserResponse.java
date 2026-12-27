package tn.esprit.autoloc.dto;

import tn.esprit.autoloc.entity.Role;

public record UserResponse(Long id, String email, Role role, String statut, String nom, String prenom, Boolean demandeVet) {
}
