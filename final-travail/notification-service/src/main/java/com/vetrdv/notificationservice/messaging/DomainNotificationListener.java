package com.vetrdv.notificationservice.messaging;

import com.vetrdv.contracts.messaging.DomainEvent;
import com.vetrdv.notificationservice.entities.Notification;
import com.vetrdv.notificationservice.entities.TypeNotif;
import com.vetrdv.notificationservice.repositories.NotificationRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

/** Consomme les evenements de User, Animal, Vet et MedicalRecord (file notification.domain). */
@Component
public class DomainNotificationListener {
    private static final Logger log = LoggerFactory.getLogger(DomainNotificationListener.class);
    private final NotificationRepository notifications;

    public DomainNotificationListener(NotificationRepository notifications) {
        this.notifications = notifications;
    }

    @RabbitListener(queues = "${vetrdv.rabbitmq.domain-queue:notification.domain}")
    public void onDomainEvent(DomainEvent event) {
        // Un message sans destinataire est ignore (pas d'exception, sinon RabbitMQ le renverrait en boucle).
        if (event == null || event.userId() == null) {
            log.warn("Evenement sans destinataire ignore : {}", event);
            return;
        }
        TypeNotif type = switch (event.source() == null ? "" : event.source()) {
            case "USER" -> switch (event.eventType() == null ? "" : event.eventType()) {
                case "VET_REQUEST" -> TypeNotif.DEMANDE_VET;
                case "VET_ACCEPTED" -> TypeNotif.DEMANDE_ACCEPTEE;
                case "VET_REFUSED" -> TypeNotif.DEMANDE_REFUSEE;
                default -> TypeNotif.COMPTE;
            };
            case "ANIMAL" -> TypeNotif.ANIMAL;
            case "VET" -> TypeNotif.VETERINAIRE;
            case "MEDICAL" -> TypeNotif.DOSSIER_MEDICAL;
            default -> TypeNotif.INFORMATION;
        };
        Notification notification = new Notification();
        notification.setUserId(event.userId());
        notification.setTypeNotif(type);
        notification.setCanal("IN_APP");
        notification.setContenu(event.message());
        notification.setStatut("PENDING");
        notification.setCreatedAt(LocalDateTime.now());
        notifications.save(notification);
        log.info("Notification persistee : {} {} #{} pour l'utilisateur {}", event.source(), event.eventType(), event.entityId(), event.userId());
    }
}
