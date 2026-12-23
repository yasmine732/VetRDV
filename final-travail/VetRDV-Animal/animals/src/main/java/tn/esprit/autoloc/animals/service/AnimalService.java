package tn.esprit.autoloc.animals.service;

import org.springframework.stereotype.Service;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import tn.esprit.autoloc.animals.client.UserClient;
import tn.esprit.autoloc.animals.entity.Animal;
import tn.esprit.autoloc.animals.repository.AnimalRepository;

import java.util.List;
import java.util.Optional;

@Service
public class AnimalService {

    private final AnimalRepository animalRepository;
    private final UserClient userClient;
    private final String internalApiKey;

    public AnimalService(AnimalRepository animalRepository, UserClient userClient,
                         @Value("${internal.api.key}") String internalApiKey) {
        this.animalRepository = animalRepository;
        this.userClient = userClient;
        this.internalApiKey = internalApiKey;
    }

    // Ajouter un animal
    public Animal ajouterAnimal(Animal animal,Long actorId,String role) {
        verifierProprietaireActeur(animal.getOwnerId(),actorId,role);
        verifierProprietaire(animal.getOwnerId());
        return animalRepository.save(animal);
    }

    // Afficher tous les animaux
    public List<Animal> afficherAnimaux(Long actorId,String role) {
        if("OWNER".equals(role))return animalRepository.findAll().stream().filter(a->java.util.Objects.equals(a.getOwnerId(),actorId)).toList();
        return animalRepository.findAll();
    }

    // Afficher un animal par ID
    public Optional<Animal> afficherAnimal(Long id,Long actorId,String role) {
        Optional<Animal> animal=animalRepository.findById(id);
        animal.ifPresent(a->verifierAcces(a,actorId,role));
        return animal;
    }

    // Modifier un animal
    public Animal modifierAnimal(Long id, Animal nouvelAnimal,Long actorId,String role) {
        Animal animal = animalRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Animal introuvable"));
        verifierAcces(animal,actorId,role);
        verifierProprietaireActeur(nouvelAnimal.getOwnerId(),actorId,role);

        if (!java.util.Objects.equals(animal.getOwnerId(), nouvelAnimal.getOwnerId())) verifierProprietaire(nouvelAnimal.getOwnerId());

        animal.setNom(nouvelAnimal.getNom());
        animal.setEspece(nouvelAnimal.getEspece());
        animal.setRace(nouvelAnimal.getRace());
        animal.setDateNaissance(nouvelAnimal.getDateNaissance());
        animal.setOwnerId(nouvelAnimal.getOwnerId());

        return animalRepository.save(animal);
    }

    // Supprimer un animal
    public void supprimerAnimal(Long id,Long actorId,String role) {
        animalRepository.findById(id).ifPresent(a->verifierAcces(a,actorId,role));
        animalRepository.deleteById(id);
    }

    private void verifierAcces(Animal animal,Long actorId,String role){if("ADMIN".equals(role)||"VET".equals(role))return;if(!"OWNER".equals(role)||!java.util.Objects.equals(animal.getOwnerId(),actorId))throw new ResponseStatusException(HttpStatus.FORBIDDEN,"Accès interdit à cet animal");}
    private void verifierProprietaireActeur(Long ownerId,Long actorId,String role){if("ADMIN".equals(role))return;if(!"OWNER".equals(role)||!java.util.Objects.equals(ownerId,actorId))throw new ResponseStatusException(HttpStatus.FORBIDDEN,"ownerId doit correspondre à l'utilisateur connecté");}

    private void verifierProprietaire(Long ownerId) {
        if (ownerId == null || ownerId <= 0) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "ownerId invalide");
        try {
            UserClient.UserDto user = userClient.findUserChecked(ownerId, internalApiKey);
            if (user == null) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Propriétaire introuvable");
            if (!"OWNER".equals(user.role()) || (user.statut() != null && !"ACTIVE".equalsIgnoreCase(user.statut()) && !"ACTIF".equalsIgnoreCase(user.statut())))
                throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Un compte OWNER actif est requis");
        } catch (feign.FeignException exception) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "User Service indisponible", exception);
        }
    }
}
