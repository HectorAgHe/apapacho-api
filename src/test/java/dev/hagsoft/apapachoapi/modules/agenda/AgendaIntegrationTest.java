package dev.hagsoft.apapachoapi.modules.agenda;

import com.jayway.jsonpath.JsonPath;
import dev.hagsoft.apapachoapi.TestcontainersConfiguration;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.util.TimeZone;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Agenda de HTTP a PostgreSQL real, con el servidor en hora de México (como la computadora de desarrollo). */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("dev")
@Import(TestcontainersConfiguration.class)
class AgendaIntegrationTest {

    private static final String ANA = "00000000-0000-7000-8000-000000000001";
    private static final String LUIS = "00000000-0000-7000-8000-000000000002";
    private static final TimeZone ORIGINAL_ZONE = TimeZone.getDefault();

    @Autowired
    private MockMvc mvc;
    @Autowired
    private JdbcTemplate jdbc;

    private String recipient;

    @BeforeAll
    static void useMexicoTime() {
        TimeZone.setDefault(TimeZone.getTimeZone("America/Mexico_City"));
    }

    @AfterAll
    static void restoreTime() {
        TimeZone.setDefault(ORIGINAL_ZONE);
    }

    @BeforeEach
    void createRecipient() throws Exception {
        String json = body(send(ANA, post("/api/v1/care-recipients"), """
                {"name": "Rosa", "timeZone": "America/Mexico_City"}"""));
        recipient = "/api/v1/care-recipients/" + JsonPath.read(json, "$.id");
    }

    @Test
    void agenda_conRepeticion_muestraCadaDiaYSoloElCumplidoComoHecho() throws Exception {
        String walk = create("TASK", "Regar plantas", "2027-01-04T20:30", "FREQ=WEEKLY;BYDAY=MO,WE");
        create("APPOINTMENT", "Dentista", "2027-01-06T10:00", null);

        // La hora se guarda tal cual, sin convertirla a UTC.
        assertThat(jdbc.queryForObject("select starts_at::text from agenda_item where id = ?::uuid",
                String.class, walk)).isEqualTo("2027-01-04 20:30:00");

        String first = body(complete(walk, "2027-01-04").andExpect(status().isCreated()));
        String again = body(complete(walk, "2027-01-04").andExpect(status().isCreated()));
        assertThat((String) JsonPath.read(again, "$.id")).isEqualTo(JsonPath.read(first, "$.id"));
        assertThat(jdbc.queryForObject("select occurrence::text from agenda_completion where agenda_item_id = ?::uuid",
                String.class, walk)).isEqualTo("2027-01-04");

        agenda("2027-01-04", "2027-01-10")
                .andExpect(jsonPath("$.length()").value(3))
                .andExpect(jsonPath("$[0].startsAt").value("2027-01-04T20:30:00"))
                .andExpect(jsonPath("$[0].completedAt").isNotEmpty())
                .andExpect(jsonPath("$[1].title").value("Dentista"))
                .andExpect(jsonPath("$[2].startsAt").value("2027-01-06T20:30:00"))
                .andExpect(jsonPath("$[2].completedAt").isEmpty());

        complete(walk, "2027-01-05").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("NOT_AN_OCCURRENCE"));
    }

    @Test
    void agenda_editarYBorrar_seReflejaEnLosDias() throws Exception {
        String id = create("APPOINTMENT", "Dentista", "2027-01-06T10:00", null);
        send(ANA, put(recipient + "/agenda-items/" + id), """
                {"type": "APPOINTMENT", "title": "Dentista", "startsAt": "2027-01-07T12:00",
                 "reminderMinutesBefore": 60}""").andExpect(status().isOk());
        agenda("2027-01-06", "2027-01-06").andExpect(jsonPath("$.length()").value(0));
        agenda("2027-01-07", "2027-01-07").andExpect(jsonPath("$[0].reminderMinutesBefore").value(60));

        send(ANA, delete(recipient + "/agenda-items/" + id), null).andExpect(status().isNoContent());
        agenda("2027-01-07", "2027-01-07").andExpect(jsonPath("$.length()").value(0));
        send(ANA, get(recipient + "/agenda-items/" + id), null).andExpect(status().isNotFound());
    }

    @Test
    void agenda_segunElRol_verEditarYConfirmar() throws Exception {
        String id = create("TASK", "Pagar la luz", "2027-01-06T10:00", null);
        String range = recipient + "/agenda?from=2027-01-06&to=2027-01-06";
        send(LUIS, get(range), null).andExpect(status().isNotFound());

        send(ANA, post(recipient + "/members"), """
                {"email": "luis@example.com", "role": "FAMILY"}""").andExpect(status().isCreated());
        send(LUIS, get(range), null).andExpect(jsonPath("$.length()").value(1));
        send(LUIS, delete(recipient + "/agenda-items/" + id), null).andExpect(status().isForbidden());
        send(LUIS, post(recipient + "/agenda-items/" + id + "/completions"), """
                {"id": "%s", "occurrence": "2027-01-06"}""".formatted(UUID.randomUUID()))
                .andExpect(status().isCreated());
    }

    @ParameterizedTest
    @CsvSource({
            "2027-01-06T10:00Z,      BAD_REQUEST",
            "2027-01-06T10:00-06:00, BAD_REQUEST",
            "2027-01-06,             BAD_REQUEST"
    })
    void create_conHoraQueNoEsLocal_devuelve400(String startsAt, String code) throws Exception {
        postItem("TASK", "x", startsAt, null).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(code));
    }

    @ParameterizedTest
    @CsvSource({
            "2027-01-10, 2027-01-09, 400",
            "2027-01-01, 2027-04-02, 200",
            "2027-01-01, 2027-04-03, 400"
    })
    void agenda_segunElRango_loAceptaORechaza(String from, String to, int expected) throws Exception {
        agenda(from, to).andExpect(status().is(expected));
    }

    private String create(String type, String title, String startsAt, String rrule) throws Exception {
        return JsonPath.read(body(postItem(type, title, startsAt, rrule).andExpect(status().isCreated())), "$.id");
    }

    private ResultActions postItem(String type, String title, String startsAt, String rrule) throws Exception {
        return send(ANA, post(recipient + "/agenda-items"), """
                {"id": "%s", "type": "%s", "title": "%s", "startsAt": "%s", "rrule": %s}""".formatted(
                UUID.randomUUID(), type, title, startsAt, rrule == null ? null : '"' + rrule + '"'));
    }

    private ResultActions complete(String itemId, String day) throws Exception {
        return send(ANA, post(recipient + "/agenda-items/" + itemId + "/completions"), """
                {"id": "%s", "occurrence": "%s"}""".formatted(UUID.randomUUID(), day));
    }

    private ResultActions agenda(String from, String to) throws Exception {
        return send(ANA, get(recipient + "/agenda?from=" + from + "&to=" + to), null);
    }

    private ResultActions send(String account, MockHttpServletRequestBuilder request, String body) throws Exception {
        request.header("X-Dev-Account-Id", account);
        if (body != null) {
            request.contentType(MediaType.APPLICATION_JSON).content(body);
        }
        return mvc.perform(request);
    }

    private static String body(ResultActions actions) throws Exception {
        return actions.andReturn().getResponse().getContentAsString();
    }
}
