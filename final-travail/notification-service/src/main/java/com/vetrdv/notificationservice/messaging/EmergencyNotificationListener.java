package com.vetrdv.notificationservice.messaging;

import com.vetrdv.notificationservice.entities.Notification;
import com.vetrdv.notificationservice.entities.TypeNotif;
import com.vetrdv.notificationservice.repositories.NotificationRepository;
import com.vetrdv.contracts.messaging.EmergencyEvent;
import com.vetrdv.contracts.messaging.AppointmentEventMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

@Component
public class EmergencyNotificationListener {
    private static final Logger log = LoggerFactory.getLogger(EmergencyNotificationListener.class);
    private final NotificationRepository notifications;

    public EmergencyNotificationListener(NotificationRepository notifications) {
        this.notifications = notifications;
    }

    @RabbitListener(queues = "${vetrdv.rabbitmq.emergency-queue}")
    public void onEmergencyEvent(EmergencyEvent event) {
        if (event.ownerId() == null || event.emergencyId() == null) {
            throw new IllegalArgumentException("L'événement d'urgence doit contenir emergencyId et ownerId");
        }
        TypeNotif type = switch (event.eventType()) {
            case "DECLARED" -> TypeNotif.URGENCE_DECLAREE;
            case "ASSIGNED" -> TypeNotif.URGENCE_ASSIGNEE;
            case "RESOLVED" -> TypeNotif.URGENCE_RESOLUE;
            case "CANCELLED" -> TypeNotif.URGENCE_ANNULEE;
            default -> throw new IllegalArgumentException("Événement d'urgence inconnu: " + event.eventType());
        };
        Notification notification = new Notification();
        notification.setUserId(event.ownerId());
        notification.setTypeNotif(type);
        notification.setCanal("IN_APP");
        notification.setContenu("Urgence : " + event.description());
        notification.setStatut("PENDING");
        notification.setCreatedAt(LocalDateTime.now());
        notifications.save(notification);
        log.info("Notification persistée pour urgence {} ({})", event.emergencyId(), type);
    }

    @RabbitListener(queues = "${vetrdv.rabbitmq.appointment-queue}")
    public void onAppointmentEvent(AppointmentEventMessage event) {
        if(event.ownerId()==null||event.appointmentId()==null)throw new IllegalArgumentException("appointmentId et ownerId obligatoires");
        TypeNotif type=switch(event.eventType()){
            case "CONFIRMED"->TypeNotif.CONFIRMATION;
            case "CANCELLED"->TypeNotif.ANNULATION;
            case "COMPLETED"->TypeNotif.FIN_CONSULTATION;
            default->TypeNotif.INFORMATION;
        };
        String contenu=switch(type){
            case CONFIRMATION->"Votre rendez-vous est confirmé par le vétérinaire. À bientôt !";
            case ANNULATION->"Votre rendez-vous a été annulé.";
            case FIN_CONSULTATION->"Au revoir ! Nous espérons que la consultation de votre animal s'est bien passée. Prenez soin de lui, et à bientôt sur VetRDV.";
            default->"Mise à jour de votre rendez-vous.";
        };
        Notification notification=new Notification();notification.setUserId(event.ownerId());notification.setTypeNotif(type);
        notification.setCanal("IN_APP");notification.setContenu(contenu);
        notification.setStatut("PENDING");notification.setCreatedAt(LocalDateTime.now());notifications.save(notification);
        log.info("Notification persistée pour rendez-vous {} ({})",event.appointmentId(),type);
    }
}
