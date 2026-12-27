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
            @Valid @RequestBody Notification notification,@RequestHeader("X-User-Id") Long actorId,@RequestHeader("X-User-Role") String role) {

        if(!"ADMIN".equals(role)&&(!"OWNER".equals(role)||!actorId.equals(notification.getUserId())))throw new org.springframework.web.server.ResponseStatusException(HttpStatus.FORBIDDEN,"userId doit correspondre à l'utilisateur connecté");

        return notificationService.addNotification(notification);
    }

    // READ : Toutes les notifications ou par utilisateur
    @GetMapping
    public List<Notification> getNotifications(
            @RequestParam(required = false) Long userId,@RequestHeader("X-User-Id") Long actorId,@RequestHeader("X-User-Role") String role) {

        if("OWNER".equals(role))userId=actorId;
        else if(!"VET".equals(role)&&!"ADMIN".equals(role))throw new org.springframework.web.server.ResponseStatusException(HttpStatus.FORBIDDEN);
        if (userId != null) {
            return notificationService.getNotificationsByUserId(userId);
        }

        return notificationService.getAllNotifications();
    }

    // READ : Notification par ID
    @GetMapping("/{id}")
    public Notification getNotificationById(
            @PathVariable String id,@RequestHeader("X-User-Id") Long actorId,@RequestHeader("X-User-Role") String role) {

        Notification n=notificationService.getNotificationById(id);authorize(n,actorId,role);return n;
    }

    // READ : Notifications par statut
    @GetMapping("/statut/{statut}")
    public List<Notification> getNotificationsByStatut(
            @PathVariable String statut,@RequestHeader("X-User-Role") String role) {
        if(!"VET".equals(role)&&!"ADMIN".equals(role))throw new org.springframework.web.server.ResponseStatusException(HttpStatus.FORBIDDEN);

        return notificationService.getNotificationsByStatut(statut);
    }

    // UPDATE
    @PutMapping("/{id}")
    public Notification updateNotification(
            @PathVariable String id,
            @Valid @RequestBody Notification notification,@RequestHeader("X-User-Id") Long actorId,@RequestHeader("X-User-Role") String role) {
        authorize(notificationService.getNotificationById(id),actorId,role);
        if(!"ADMIN".equals(role)&&!actorId.equals(notification.getUserId()))throw new org.springframework.web.server.ResponseStatusException(HttpStatus.FORBIDDEN);

        return notificationService.updateNotification(id, notification);
    }

    // Marquer une notification comme lue
    @PutMapping("/{id}/read")
    public Notification markAsRead(@PathVariable String id,@RequestHeader("X-User-Id") Long actorId,@RequestHeader("X-User-Role") String role) {
        authorize(notificationService.getNotificationById(id),actorId,role);

        return notificationService.markAsRead(id);
    }

    // DELETE
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteNotification(@PathVariable String id,@RequestHeader("X-User-Id") Long actorId,@RequestHeader("X-User-Role") String role) {
        authorize(notificationService.getNotificationById(id),actorId,role);

        notificationService.deleteNotification(id);
    }

    private void authorize(Notification n,Long userId,String role){if(!"ADMIN".equals(role)&&(!"OWNER".equals(role)||!userId.equals(n.getUserId())))throw new org.springframework.web.server.ResponseStatusException(HttpStatus.FORBIDDEN,"Accès interdit à cette notification");}
}
