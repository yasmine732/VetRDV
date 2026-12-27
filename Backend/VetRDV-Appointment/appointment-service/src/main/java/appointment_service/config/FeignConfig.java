package appointment_service.config;

import appointment_service.client.VetRdvErrorDecoder;
import feign.codec.ErrorDecoder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Configuration commune à tous les clients OpenFeign d'Appointment. */
@Configuration
public class FeignConfig {

    /** ErrorDecoder utilisé par AnimalClient, VetClient et UserClient. */
    @Bean
    public ErrorDecoder vetRdvErrorDecoder() {
        return new VetRdvErrorDecoder();
    }
}
