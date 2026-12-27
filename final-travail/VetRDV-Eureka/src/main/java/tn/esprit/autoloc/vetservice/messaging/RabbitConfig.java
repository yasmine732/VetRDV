package tn.esprit.autoloc.vetservice.messaging;

import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.support.converter.JacksonJsonMessageConverter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Exchange commun + conversion JSON des messages RabbitMQ. */
@Configuration
public class RabbitConfig {
    @Bean JacksonJsonMessageConverter vetRdvMessageConverter() { return new JacksonJsonMessageConverter("com.vetrdv.contracts.messaging"); }
    @Bean TopicExchange vetRdvEventsExchange(@Value("${vetrdv.rabbitmq.exchange:vetrdv.events}") String name) { return new TopicExchange(name, true, false); }
}
