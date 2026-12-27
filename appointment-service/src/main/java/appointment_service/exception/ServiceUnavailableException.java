package appointment_service.exception;

/** Levee quand un autre microservice ne repond pas (arrete, absent d'Eureka) : traduite en HTTP 503. */
public class ServiceUnavailableException extends RuntimeException {

    public ServiceUnavailableException(String message) {
        super(message);
    }
}
