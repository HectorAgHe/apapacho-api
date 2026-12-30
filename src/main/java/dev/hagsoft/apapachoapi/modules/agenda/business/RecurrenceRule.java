package dev.hagsoft.apapachoapi.modules.agenda.business;

import dev.hagsoft.apapachoapi.shared.error.ApiException;
import dev.hagsoft.apapachoapi.shared.error.ErrorCode;

import java.time.DateTimeException;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.time.format.ResolverStyle;
import java.time.temporal.ChronoUnit;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Regla de repetición en el formato estándar RRULE (RFC 5545), el mismo que usan Google Calendar y
 * los paquetes de Flutter. Solo aceptamos lo que la app necesita:
 *
 * <pre>
 * FREQ=DAILY                         todos los días
 * FREQ=WEEKLY;BYDAY=MO,WE,FR         lunes, miércoles y viernes
 * FREQ=MONTHLY                       el mismo día de cada mes
 * FREQ=MONTHLY;INTERVAL=3            cada 3 meses
 * FREQ=YEARLY                        cada año (cumpleaños)
 * ...;UNTIL=20270331T235959          hasta esa fecha y hora local
 * </pre>
 *
 * <p>Si el mes no tiene ese día (31 de febrero), ese mes se salta, como indica el estándar.</p>
 */
final class RecurrenceRule {

    private enum Frequency { DAILY, WEEKLY, MONTHLY, YEARLY }

    private static final int MAX_INTERVAL = 99;
    /** STRICT rechaza fechas que no existen; sin él, Java cambiaría 30 de febrero por 28. */
    private static final DateTimeFormatter UNTIL_FORMAT =
            DateTimeFormatter.ofPattern("uuuuMMdd'T'HHmmss").withResolverStyle(ResolverStyle.STRICT);
    /** Mismo orden que DayOfWeek: el índice 0 es lunes. */
    private static final List<String> DAY_CODES = List.of("MO", "TU", "WE", "TH", "FR", "SA", "SU");

    private final LocalDateTime start;
    private final Frequency frequency;
    private final int interval;
    private final Set<DayOfWeek> days;
    private final LocalDateTime until;

    private RecurrenceRule(LocalDateTime start, Frequency frequency, int interval,
                           Set<DayOfWeek> days, LocalDateTime until) {
        this.start = start;
        this.frequency = frequency;
        this.interval = interval;
        this.days = days;
        this.until = until;
    }

    /** @throws ApiException con INVALID_RECURRENCE si la regla no se entiende o no concuerda con el inicio */
    static RecurrenceRule parse(String rrule, LocalDateTime start) {
        Map<String, String> parts = split(rrule);
        try {
            Frequency frequency = Frequency.valueOf(parts.getOrDefault("FREQ", ""));
            int interval = Integer.parseInt(parts.getOrDefault("INTERVAL", "1"));
            LocalDateTime until = parts.containsKey("UNTIL")
                    ? LocalDateTime.parse(parts.get("UNTIL"), UNTIL_FORMAT) : null;
            Set<DayOfWeek> days = parseDays(parts.get("BYDAY"));

            if (interval < 1 || interval > MAX_INTERVAL) {
                throw invalid("INTERVAL debe estar entre 1 y " + MAX_INTERVAL + ".");
            }
            if ((frequency == Frequency.WEEKLY) == days.isEmpty()) {
                throw invalid("BYDAY es obligatorio con WEEKLY y no se usa con las demás frecuencias.");
            }
            if (!days.isEmpty() && !days.contains(start.getDayOfWeek())) {
                throw invalid("El día de startsAt debe ser uno de los días de BYDAY.");
            }
            if (until != null && until.isBefore(start)) {
                throw invalid("UNTIL no puede ser anterior a startsAt.");
            }
            return new RecurrenceRule(start, frequency, interval, days, until);
        } catch (IllegalArgumentException | DateTimeException ex) {
            throw invalid("Ejemplo válido: FREQ=WEEKLY;BYDAY=MO,WE");
        }
    }

    boolean occursOn(LocalDate date) {
        LocalDate first = start.toLocalDate();
        if (date.isBefore(first) || (until != null && date.atTime(start.toLocalTime()).isAfter(until))) {
            return false;
        }
        return switch (frequency) {
            case DAILY -> ChronoUnit.DAYS.between(first, date) % interval == 0;
            case WEEKLY -> days.contains(date.getDayOfWeek())
                    && ChronoUnit.WEEKS.between(monday(first), monday(date)) % interval == 0;
            case MONTHLY -> date.getDayOfMonth() == first.getDayOfMonth()
                    && ChronoUnit.MONTHS.between(YearMonth.from(first), YearMonth.from(date)) % interval == 0;
            case YEARLY -> date.getDayOfMonth() == first.getDayOfMonth()
                    && date.getMonth() == first.getMonth()
                    && (date.getYear() - first.getYear()) % interval == 0;
        };
    }

    private static LocalDate monday(LocalDate date) {
        return date.with(DayOfWeek.MONDAY);
    }

    private static Map<String, String> split(String rrule) {
        Map<String, String> parts = new HashMap<>();
        for (String part : rrule.split(";", -1)) {
            String[] pair = part.split("=", -1);
            boolean known = pair.length == 2 && Set.of("FREQ", "INTERVAL", "BYDAY", "UNTIL").contains(pair[0]);
            if (!known || parts.put(pair[0], pair[1]) != null) {
                throw invalid("Solo se aceptan FREQ, INTERVAL, BYDAY y UNTIL, una vez cada uno.");
            }
        }
        return parts;
    }

    private static Set<DayOfWeek> parseDays(String byDay) {
        Set<DayOfWeek> days = EnumSet.noneOf(DayOfWeek.class);
        if (byDay != null) {
            for (String code : byDay.split(",", -1)) {
                // indexOf devuelve -1 si no existe; DayOfWeek.of(0) lo rechaza.
                days.add(DayOfWeek.of(DAY_CODES.indexOf(code) + 1));
            }
        }
        return days;
    }

    private static ApiException invalid(String detail) {
        return new ApiException(ErrorCode.INVALID_RECURRENCE, "Repetición no válida. " + detail);
    }
}
