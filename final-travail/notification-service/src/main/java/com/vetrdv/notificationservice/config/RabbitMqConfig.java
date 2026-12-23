package com.vetrdv.notificationservice.config;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.amqp.support.converter.JacksonJsonMessageConverter;

@Configuration
public class RabbitMqConfig {
    @Bean JacksonJsonMessageConverter vetRdvMessageConverter(){return new JacksonJsonMessageConverter("com.vetrdv.contracts.messaging");}
    @Bean
    TopicExchange vetRdvEventsExchange(@Value("${vetrdv.rabbitmq.exchange}") String name) {
        return new TopicExchange(name, true, false);
    }

    @Bean
    Queue emergencyNotificationQueue(@Value("${vetrdv.rabbitmq.emergency-queue}") String name) {
        return new Queue(name, true);
    }

    @Bean
    Binding emergencyNotificationBinding(Queue emergencyNotificationQueue,
                                         TopicExchange vetRdvEventsExchange,
                                         @Value("${vetrdv.rabbitmq.emergency-routing-key}") String routingKey) {
        return BindingBuilder.bind(emergencyNotificationQueue).to(vetRdvEventsExchange).with(routingKey);
    }
    @Bean Queue appointmentNotificationQueue(@Value("${vetrdv.rabbitmq.appointment-queue:notification.appointment}") String name) { return new Queue(name,true); }
    @Bean Binding appointmentNotificationBinding(Queue appointmentNotificationQueue,TopicExchange vetRdvEventsExchange,
            @Value("${vetrdv.rabbitmq.appointment-routing-key:appointment.#}") String key) {
        return BindingBuilder.bind(appointmentNotificationQueue).to(vetRdvEventsExchange).with(key);
    }
}
