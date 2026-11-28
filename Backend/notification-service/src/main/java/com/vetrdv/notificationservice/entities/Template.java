package com.vetrdv.notificationservice.entities;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import lombok.*;

@Entity
@Table(name = "templates")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class Template {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank(message = "Le code est obligatoire")
    @Size(max = 100)
    @Column(nullable = false, unique = true, length = 100)
    private String code;

    @NotBlank(message = "Le sujet est obligatoire")
    @Size(max = 255)
    @Column(nullable = false, length = 255)
    private String sujet;

    @NotBlank(message = "Le corps du message est obligatoire")
    @Column(nullable = false, columnDefinition = "TEXT")
    private String corps;
}