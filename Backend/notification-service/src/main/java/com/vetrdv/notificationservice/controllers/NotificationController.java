package com.vetrdv.notificationservice.controllers;

import com.vetrdv.notificationservice.entities.Notification;
import com.vetrdv.notificationservice.services.NotificationService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import jakarta.validation.Valid;

import java.util.List;

@RestController
@RequestMapping("/notifications")
@RequiredArgsConstructor
public class NotificationController {

    private final NotificationService notificationService;

    // CREATE
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Notification addNotification(
            @Valid @RequestBody Notification notification) {

        return notificationService.addNotification(notification);
    }

    // READ : Toutes les notifications ou par utilisateur
    @GetMapping
    public List<Notification> getNotifications(
            @RequestParam(required = false) Long userId) {

        if (userId != null) {
            return notificationService.getNotificationsByUserId(userId);
        }

        return notificationService.getAllNotifications();
    }

    // READ : Notification par ID
    @GetMapping("/{id}")
    public Notification getNotificationById(
            @PathVariable String id) {

        return notificationService.getNotificationById(id);
    }

    // READ : Notifications par statut
    @GetMapping("/statut/{statut}")
    public List<Notification> getNotificationsByStatut(
            @PathVariable String statut) {

        return notificationService.getNotificationsByStatut(statut);
    }

    // UPDATE
    @PutMapping("/{id}")
    public Notification updateNotification(
            @PathVariable String id,
            @Valid @RequestBody Notification notification) {

        return notificationService.updateNotification(id, notification);
    }

    // Marquer une notification comme lue
    @PutMapping("/{id}/read")
    public Notification markAsRead(@PathVariable String id) {

        return notificationService.markAsRead(id);
    }

    // DELETE
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteNotification(@PathVariable String id) {

        notificationService.deleteNotification(id);
    }
}