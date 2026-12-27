package appointment_service.event;
import org.springframework.amqp.core.*;
import org.springframework.amqp.support.converter.JacksonJsonMessageConverter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
@Configuration public class RabbitConfig {
 @Bean JacksonJsonMessageConverter vetRdvMessageConverter(){return new JacksonJsonMessageConverter("com.vetrdv.contracts.messaging");}
 @Bean TopicExchange vetRdvEventsExchange(@Value("${vetrdv.rabbitmq.exchange}") String name){return new TopicExchange(name,true,false);}
 @Bean Queue appointmentNotificationQueue(@Value("${vetrdv.rabbitmq.appointment-queue}") String name){return new Queue(name,true);}
 @Bean Binding appointmentNotificationBinding(Queue appointmentNotificationQueue,TopicExchange vetRdvEventsExchange,@Value("${vetrdv.rabbitmq.appointment-routing-key}") String key){return BindingBuilder.bind(appointmentNotificationQueue).to(vetRdvEventsExchange).with(key);}
}
