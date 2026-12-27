package tn.esprit.autoloc.dto;

import tn.esprit.autoloc.entity.Role;

public class UserRequest {

    private String email;
    private String motDePasse;
    private Role role;
    private String statut;
    private String nom;
    private String prenom;
    private Boolean demandeVet;

    public String getNom() { return nom; }
    public void setNom(String nom) { this.nom = nom; }
    public String getPrenom() { return prenom; }
    public void setPrenom(String prenom) { this.prenom = prenom; }
    public Boolean getDemandeVet() { return demandeVet; }
    public void setDemandeVet(Boolean demandeVet) { this.demandeVet = demandeVet; }

    public UserRequest() {
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getMotDePasse() {
        return motDePasse;
    }

    public void setMotDePasse(String motDePasse) {
        this.motDePasse = motDePasse;
    }

    public Role getRole() {
        return role;
    }

    public void setRole(Role role) {
        this.role = role;
    }

    public String getStatut() {
        return statut;
    }

    public void setStatut(String statut) {
        this.statut = statut;
    }
}