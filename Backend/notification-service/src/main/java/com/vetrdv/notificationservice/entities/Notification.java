package com.vetrdv.notificationservice.entities;

import jakarta.validation.constraints.*;
import lombok.*;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.LocalDateTime;

@Document(collection = "notifications")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class Notification {

    @Id
    private String id;

    @NotNull(message = "L'identifiant utilisateur est obligatoire")
    @Positive(message = "L'identifiant utilisateur doit etre positif")
    private Long userId;

    @NotNull(message = "Le type de notification est obligatoire")
    private TypeNotif typeNotif;

    @NotBlank(message = "Le canal est obligatoire")
    @Size(max = 30)
    private String canal = "EMAIL";

    @NotBlank(message = "Le contenu est obligatoire")
    private String contenu;

    @NotBlank(message = "Le statut est obligatoire")
    @Size(max = 30)
    private String statut = "PENDING";

    private LocalDateTime createdAt;
}