package com.vetrdv.notificationservice.services;

import com.vetrdv.notificationservice.entities.Notification;
import com.vetrdv.notificationservice.repositories.NotificationRepository;
import com.vetrdv.notificationservice.clients.UserClient;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.beans.factory.annotation.Value;

import java.util.List;
import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class NotificationService {

    private final NotificationRepository notificationRepository;
    private final UserClient userClient;
    @Value("${internal.api.key}") private String internalApiKey;

    // CREATE : Ajouter une notification
    public Notification addNotification(Notification notification) {

        verifierDestinataire(notification.getUserId());

        notification.setId(null);
        notification.setCreatedAt(LocalDateTime.now());

        return notificationRepository.save(notification);
    }

    // READ : Afficher toutes les notifications
    public List<Notification> getAllNotifications() {
        return notificationRepository.findAll();
    }

    // READ : Rechercher une notification par ID
    public Notification getNotificationById(String id) {

        return notificationRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Notification introuvable"));
    }

    // READ : Notifications d'un utilisateur
    public List<Notification> getNotificationsByUserId(Long userId) {
        return notificationRepository.findByUserId(userId);
    }

    // READ : Notifications par statut
    public List<Notification> getNotificationsByStatut(String statut) {
        return notificationRepository.findByStatut(statut);
    }

    // UPDATE : Modifier une notification
    public Notification updateNotification(String id,
                                           Notification notification) {

        Notification existing = getNotificationById(id);

        existing.setUserId(notification.getUserId());
        verifierDestinataire(notification.getUserId());
        existing.setTypeNotif(notification.getTypeNotif());
        existing.setCanal(notification.getCanal());
        existing.setContenu(notification.getContenu());
        existing.setStatut(notification.getStatut());

        return notificationRepository.save(existing);
    }

    private void verifierDestinataire(Long userId) {
        if (userId == null) throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"userId obligatoire");
        try {
            var user = userClient.findUserChecked(userId, internalApiKey);
            if (user == null) throw new ResponseStatusException(HttpStatus.NOT_FOUND,"Utilisateur destinataire introuvable");
            String status = String.valueOf(user.get("statut"));
            if (!"null".equals(status) && !"ACTIVE".equalsIgnoreCase(status) && !"ACTIF".equalsIgnoreCase(status))
                throw new ResponseStatusException(HttpStatus.CONFLICT,"Le compte destinataire est inactif");
            userClient.findEmail(userId, internalApiKey);
        } catch (feign.FeignException e) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,"User Service indisponible",e);
        }
    }

    // UPDATE : Marquer une notification comme lue
    public Notification markAsRead(String id) {

        Notification notification = getNotificationById(id);

        notification.setStatut("READ");

        return notificationRepository.save(notification);
    }

    // DELETE : Supprimer une notification
    public void deleteNotification(String id) {

        Notification notification = getNotificationById(id);

        notificationRepository.delete(notification);
    }
}
