
package tn.esprit.autoloc.animals.controller;

import org.springframework.web.bind.annotation.*;
import tn.esprit.autoloc.animals.entity.Animal;
import tn.esprit.autoloc.animals.service.AnimalService;

import java.util.List;
import java.util.Optional;

@RestController
@RequestMapping("/animals")
public class AnimalController {

    private final AnimalService animalService;

    public AnimalController(AnimalService animalService) {
        this.animalService = animalService;
    }

    // Ajouter un animal
    @PostMapping
    public Animal ajouterAnimal(@RequestBody Animal animal,@RequestHeader("X-User-Id") Long actorId,@RequestHeader("X-User-Role") String role) {
        return animalService.ajouterAnimal(animal,actorId,role);
    }

    // Afficher tous les animaux
    @GetMapping
    public List<Animal> afficherAnimaux(@RequestHeader("X-User-Id") Long actorId,@RequestHeader("X-User-Role") String role) {
        return animalService.afficherAnimaux(actorId,role);
    }

    // Afficher un animal par ID
    @GetMapping("/{id}")
    public Optional<Animal> afficherAnimal(@PathVariable Long id,@RequestHeader("X-User-Id") Long actorId,@RequestHeader("X-User-Role") String role) {
        return animalService.afficherAnimal(id,actorId,role);
    }

    // Modifier un animal
    @PutMapping("/{id}")
    public Animal modifierAnimal(
            @PathVariable Long id,
            @RequestBody Animal animal,@RequestHeader("X-User-Id") Long actorId,@RequestHeader("X-User-Role") String role) {
        return animalService.modifierAnimal(id, animal,actorId,role);
    }

    // Supprimer un animal
    @DeleteMapping("/{id}")
    public void supprimerAnimal(@PathVariable Long id,@RequestHeader("X-User-Id") Long actorId,@RequestHeader("X-User-Role") String role) {
        animalService.supprimerAnimal(id,actorId,role);
    }
}
