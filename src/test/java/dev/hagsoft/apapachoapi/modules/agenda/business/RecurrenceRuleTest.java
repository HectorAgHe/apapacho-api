package dev.hagsoft.apapachoapi.modules.agenda.business;

import dev.hagsoft.apapachoapi.shared.error.ApiException;
import dev.hagsoft.apapachoapi.shared.error.ErrorCode;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class RecurrenceRuleTest {

    /** Cada fila: regla | inicio | hasta qué día revisar | días en que debe tocar. */
    @ParameterizedTest
    @CsvSource(delimiter = '|', textBlock = """
            FREQ=DAILY;INTERVAL=2                 | 2027-01-04T08:00 | 2027-01-09 | 2027-01-04 2027-01-06 2027-01-08
            FREQ=WEEKLY;BYDAY=MO,WE               | 2027-01-06T08:00 | 2027-01-13 | 2027-01-06 2027-01-11 2027-01-13
            FREQ=WEEKLY;INTERVAL=2;BYDAY=MO,SU    | 2027-01-04T08:00 | 2027-01-24 | 2027-01-04 2027-01-10 2027-01-18 2027-01-24
            FREQ=MONTHLY                          | 2027-01-31T08:00 | 2027-04-30 | 2027-01-31 2027-03-31
            FREQ=MONTHLY;INTERVAL=3               | 2027-01-05T08:00 | 2027-07-31 | 2027-01-05 2027-04-05 2027-07-05
            FREQ=YEARLY                           | 2028-02-29T08:00 | 2032-03-01 | 2028-02-29 2032-02-29
            FREQ=DAILY;UNTIL=20270106T080000      | 2027-01-04T08:00 | 2027-01-10 | 2027-01-04 2027-01-05 2027-01-06
            FREQ=DAILY;UNTIL=20270106T075959      | 2027-01-04T08:00 | 2027-01-10 | 2027-01-04 2027-01-05
            """)
    void occursOn_segunLaRegla_tocaSoloLosDiasEsperados(String rrule, LocalDateTime start, LocalDate last,
                                                        String expected) {
        RecurrenceRule rule = RecurrenceRule.parse(rrule, start);
        String actual = start.toLocalDate().minusDays(40).datesUntil(last.plusDays(1))
                .filter(rule::occursOn).map(LocalDate::toString).collect(Collectors.joining(" "));
        assertThat(actual).isEqualTo(expected);
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "DAILY", "FREQ=HOURLY", "FREQ=DAILY;", "FREQ=DAILY;FREQ=DAILY", "FREQ=DAILY;COUNT=3",
            "FREQ=DAILY;INTERVAL=0", "FREQ=DAILY;INTERVAL=x", "FREQ=DAILY;BYDAY=MO", "FREQ=WEEKLY",
            "FREQ=WEEKLY;BYDAY=XX", "FREQ=WEEKLY;BYDAY=", "FREQ=WEEKLY;BYDAY=TU", "FREQ=DAILY;UNTIL=20270230T000000",
            "FREQ=DAILY;UNTIL=20260101T000000"})
    void parse_conReglaInvalida_respondeInvalidRecurrence(String rrule) {
        LocalDateTime monday = LocalDateTime.parse("2027-01-04T08:00");
        assertThatThrownBy(() -> RecurrenceRule.parse(rrule, monday)).isInstanceOfSatisfying(ApiException.class,
                ex -> assertThat(ex.getErrorCode()).isEqualTo(ErrorCode.INVALID_RECURRENCE));
    }
}
