package com.vetrdv.notificationservice.controllers;

import com.vetrdv.notificationservice.entities.Template;
import com.vetrdv.notificationservice.services.TemplateService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import jakarta.validation.Valid;
import java.util.List;

@RestController
@RequestMapping("/templates")
@RequiredArgsConstructor
public class TemplateController {

    private final TemplateService templateService;

    // CREATE
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Template addTemplate(
            @Valid @RequestBody Template template) {

        return templateService.addTemplate(template);
    }

    // READ : Tous les templates
    @GetMapping
    public List<Template> getAllTemplates() {

        return templateService.getAllTemplates();
    }

    // READ : Template par ID
    @GetMapping("/{id}")
    public Template getTemplateById(@PathVariable Long id) {

        return templateService.getTemplateById(id);
    }

    // READ : Template par code
    @GetMapping("/code/{code}")
    public Template getTemplateByCode(@PathVariable String code) {

        return templateService.getTemplateByCode(code);
    }

    // UPDATE
    @PutMapping("/{id}")
    public Template updateTemplate(
            @PathVariable Long id,
            @Valid @RequestBody Template template) {

        return templateService.updateTemplate(id, template);
    }

    // DELETE
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteTemplate(@PathVariable Long id) {

        templateService.deleteTemplate(id);
    }
}