package com.vetrdv.notificationservice.repositories;

import com.vetrdv.notificationservice.entities.Template;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface TemplateRepository
        extends JpaRepository<Template, Long> {

    Optional<Template> findByCode(String code);
}