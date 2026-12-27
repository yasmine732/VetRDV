package appointment_service.exception;

/** Données métier invalides (par exemple une heure hors des horaires d'ouverture) : traduite en HTTP 400. */
public class BadRequestException extends RuntimeException {
    public BadRequestException(String message) { super(message); }
}
