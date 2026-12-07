package com.vetrdv.notificationservice.services;

import com.vetrdv.notificationservice.entities.Template;
import com.vetrdv.notificationservice.repositories.TemplateRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
@RequiredArgsConstructor
public class TemplateService {

    private final TemplateRepository templateRepository;

    // CREATE : Ajouter un modèle
    public Template addTemplate(Template template) {

        if (templateRepository.findByCode(template.getCode()).isPresent()) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Ce code existe déjà");
        }

        template.setId(null);

        return templateRepository.save(template);
    }

    // READ : Afficher tous les modèles
    public List<Template> getAllTemplates() {
        return templateRepository.findAll();
    }

    // READ : Rechercher un modèle par ID
    public Template getTemplateById(String id) {

        return templateRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Template introuvable"));
    }

    // READ : Rechercher un modèle par code
    public Template getTemplateByCode(String code) {

        return templateRepository.findByCode(code)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Template introuvable"));
    }

    // UPDATE : Modifier un modèle
    public Template updateTemplate(String id, Template template) {

        Template existing = getTemplateById(id);

        templateRepository.findByCode(template.getCode())
                .ifPresent(t -> {
                    if (!t.getId().equals(id)) {
                        throw new ResponseStatusException(
                                HttpStatus.CONFLICT,
                                "Ce code existe déjà");
                    }
                });

        existing.setCode(template.getCode());
        existing.setSujet(template.getSujet());
        existing.setCorps(template.getCorps());

        return templateRepository.save(existing);
    }

    // DELETE : Supprimer un modèle
    public void deleteTemplate(String id) {

        Template template = getTemplateById(id);

        templateRepository.delete(template);
    }
}