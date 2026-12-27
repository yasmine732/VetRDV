package appointment_service.service;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;

/** Horaires fixes de tous les vétérinaires : du lundi au vendredi, de 9h à 17h, par tranches de 30 minutes. */
public final class Horaires {
    public static final LocalTime OUVERTURE = LocalTime.of(9, 0);
    public static final LocalTime FERMETURE = LocalTime.of(17, 0);
    public static final int DUREE_MINUTES = 30;
    public static final ZoneId ZONE = ZoneId.of("Africa/Tunis");

    private Horaires() { }

    public static LocalDateTime maintenant() { return LocalDateTime.now(ZONE); }

    public static boolean jourOuvre(LocalDate jour) {
        return jour.getDayOfWeek() != DayOfWeek.SATURDAY && jour.getDayOfWeek() != DayOfWeek.SUNDAY;
    }

    /** Heures de début possibles pour un jour (vide le week-end). */
    public static List<LocalDateTime> tranches(LocalDate jour) {
        List<LocalDateTime> result = new ArrayList<>();
        if (!jourOuvre(jour)) return result;
        for (LocalTime t = OUVERTURE; t.isBefore(FERMETURE); t = t.plusMinutes(DUREE_MINUTES)) result.add(jour.atTime(t));
        return result;
    }

    /** null si l'heure est valide, sinon le message d'erreur. */
    public static String erreur(LocalDateTime dateHeure) {
        if (dateHeure == null) return "dateHeure est obligatoire";
        if (!jourOuvre(dateHeure.toLocalDate())) return "Le cabinet est fermé le week-end";
        LocalTime t = dateHeure.toLocalTime();
        if (t.isBefore(OUVERTURE) || !t.plusMinutes(DUREE_MINUTES).isAfter(OUVERTURE) || t.plusMinutes(DUREE_MINUTES).isAfter(FERMETURE))
            return "Les rendez-vous sont possibles de 9h à 17h";
        if (t.getMinute() % DUREE_MINUTES != 0 || t.getSecond() != 0) return "Choisissez une heure pile ou une demi-heure";
        if (!dateHeure.isAfter(maintenant())) return "Cette heure est déjà passée";
        return null;
    }
}
