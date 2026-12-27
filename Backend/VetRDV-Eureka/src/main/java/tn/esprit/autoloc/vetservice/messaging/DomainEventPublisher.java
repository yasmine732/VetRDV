package tn.esprit.autoloc.vetservice.messaging;

import com.vetrdv.contracts.messaging.DomainEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * Communication asynchrone : publie un evenement sur RabbitMQ sans attendre de reponse.
 * Si RabbitMQ est indisponible, l'operation metier n'echoue pas : l'erreur est seulement journalisee.
 */
@Component
public class DomainEventPublisher {
    private static final Logger log = LoggerFactory.getLogger(DomainEventPublisher.class);
    private final RabbitTemplate rabbit;
    private final String exchange;

    public DomainEventPublisher(RabbitTemplate rabbit, @Value("${vetrdv.rabbitmq.exchange:vetrdv.events}") String exchange) {
        this.rabbit = rabbit;
        this.exchange = exchange;
    }

    public void publish(String routingKey, DomainEvent event) {
        try {
            rabbit.convertAndSend(exchange, routingKey, event);
            log.info("Evenement publie sur {} ({}) : {}", exchange, routingKey, event);
        } catch (RuntimeException e) {
            log.warn("RabbitMQ indisponible ; evenement {} non publie : {}", routingKey, e.getMessage());
        }
    }
}
