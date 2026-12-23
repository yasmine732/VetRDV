package appointment_service.exception;

/**
 * Levée quand un autre microservice répond, mais avec un JSON qui ne correspond pas
 * au DTO attendu (feign.codec.DecodeException) : traduite en HTTP 502 Bad Gateway.
 */
public class BadGatewayException extends RuntimeException {

    public BadGatewayException(String message) {
        super(message);
    }
}
