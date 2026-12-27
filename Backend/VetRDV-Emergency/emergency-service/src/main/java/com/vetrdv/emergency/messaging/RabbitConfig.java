package com.vetrdv.emergency.messaging;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.amqp.support.converter.JacksonJsonMessageConverter;
@Configuration
public class RabbitConfig {
    @Bean JacksonJsonMessageConverter vetRdvMessageConverter(){return new JacksonJsonMessageConverter("com.vetrdv.contracts.messaging");}
    @Bean TopicExchange vetRdvEventsExchange(@Value("${vetrdv.rabbitmq.exchange}") String name) { return new TopicExchange(name, true, false); }
    @Bean Queue emergencyNotificationQueue(@Value("${vetrdv.rabbitmq.emergency-queue:notification.emergency}") String name) { return new Queue(name, true); }
    @Bean Binding emergencyNotificationBinding(Queue emergencyNotificationQueue, TopicExchange vetRdvEventsExchange,
            @Value("${vetrdv.rabbitmq.emergency-routing-key:emergency.#}") String key) {
        return BindingBuilder.bind(emergencyNotificationQueue).to(vetRdvEventsExchange).with(key);
    }
}
