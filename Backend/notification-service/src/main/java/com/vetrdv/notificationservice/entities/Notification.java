package com.vetrdv.notificationservice.entities;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import lombok.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "notifications")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class Notification {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotNull(message = "L'identifiant utilisateur est obligatoire")
    @Positive(message = "L'identifiant utilisateur doit etre positif")
    @Column(name = "user_id", nullable = false)
    private Long userId;

    @NotNull(message = "Le type de notification est obligatoire")
    @Enumerated(EnumType.STRING)
    @Column(name = "type_notif", nullable = false)
    private TypeNotif typeNotif;

    @NotBlank(message = "Le canal est obligatoire")
    @Size(max = 30)
    @Column(nullable = false, length = 30)
    private String canal = "EMAIL";

    @NotBlank(message = "Le contenu est obligatoire")
    @Column(nullable = false, columnDefinition = "TEXT")
    private String contenu;

    @NotBlank(message = "Le statut est obligatoire")
    @Size(max = 30)
    @Column(nullable = false, length = 30)
    private String statut = "PENDING";

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @PrePersist
    public void prePersist() {
        createdAt = LocalDateTime.now();
    }
}