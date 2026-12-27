package appointment_service.event;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.context.event.EventListener;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Value;
import com.vetrdv.contracts.messaging.AppointmentEventMessage;

/**
 * Reçoit les événements une fois la transaction validée en base (AFTER_COMMIT par défaut) :
 * on ne prévient jamais les autres services d'un changement qui aurait été annulé.
 *
 * Aujourd'hui l'événement est seulement journalisé. Quand RabbitMQ sera en place,
 * c'est ici qu'on enverra le message vers Notification Service et Vet Service.
 */
@Component
public class AppointmentEventListener {

    private static final Logger log = LoggerFactory.getLogger(AppointmentEventListener.class);
    private final RabbitTemplate rabbit;
    private final String exchange;
    public AppointmentEventListener(RabbitTemplate rabbit,@Value("${vetrdv.rabbitmq.exchange}") String exchange){this.rabbit=rabbit;this.exchange=exchange;}

    @EventListener
    public void onConfirmed(AppointmentConfirmedEvent event) {
        log.info("AppointmentConfirmed : {}", event);
        publish(new AppointmentEventMessage(event.appointmentId(),event.ownerId(),event.animalId(),event.vetId(),event.slotId(),"CONFIRMED"),"appointment.confirmed");
    }

    @EventListener
    public void onCancelled(AppointmentCancelledEvent event) {
        log.info("AppointmentCancelled : {}", event);
        publish(new AppointmentEventMessage(event.appointmentId(),event.ownerId(),event.animalId(),event.vetId(),event.slotId(),"CANCELLED"),"appointment.cancelled");
    }
    @EventListener
    public void onCompleted(AppointmentCompletedEvent event) {
        log.info("AppointmentCompleted : {}", event);
        publish(new AppointmentEventMessage(event.appointmentId(),event.ownerId(),event.animalId(),event.vetId(),event.slotId(),"COMPLETED"),"appointment.completed");
    }

    private void publish(AppointmentEventMessage event,String key){try{rabbit.convertAndSend(exchange,key,event);}catch(RuntimeException e){log.warn("RabbitMQ indisponible; événement {} du rendez-vous {} non publié",event.eventType(),event.appointmentId());}}
}
