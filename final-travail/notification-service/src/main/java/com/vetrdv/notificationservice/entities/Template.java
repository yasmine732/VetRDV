package com.vetrdv.notificationservice.entities;

import jakarta.validation.constraints.*;
import lombok.*;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.index.Indexed;

@Document(collection = "templates")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class Template {

    @Id
    private String id;

    @NotBlank(message = "Le code est obligatoire")
    @Size(max = 100)
    @Indexed(unique = true)
    private String code;

    @NotBlank(message = "Le sujet est obligatoire")
    @Size(max = 255)
    private String sujet;

    @NotBlank(message = "Le corps du message est obligatoire")
    private String corps;
}