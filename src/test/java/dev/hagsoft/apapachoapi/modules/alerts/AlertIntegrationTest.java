package dev.hagsoft.apapachoapi.modules.alerts;

import com.jayway.jsonpath.JsonPath;
import dev.hagsoft.apapachoapi.TestcontainersConfiguration;
import dev.hagsoft.apapachoapi.modules.alerts.business.AlertEscalationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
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

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * El SOS de HTTP a PostgreSQL real. La tarea programada casi no corre (cada hora): la prueba adelanta el
 * reloj de la alerta en la base y escala a mano, para no depender de esperas.
 */
@SpringBootTest(properties = "apapacho.alerts.check-every=1h")
@AutoConfigureMockMvc
@ActiveProfiles("dev")
@Import(TestcontainersConfiguration.class)
class AlertIntegrationTest {

    private static final String ANA = "00000000-0000-7000-8000-000000000001";
    private static final String LUIS = "00000000-0000-7000-8000-000000000002";

    @Autowired
    private MockMvc mvc;
    @Autowired
    private JdbcTemplate jdbc;
    @Autowired
    private AlertEscalationService escalation;

    private String recipientId;
    private String alerts;

    /** Círculo de Rosa: Luis es el primer contacto de emergencia y Ana la segunda. */
    @BeforeEach
    void createCircle() throws Exception {
        recipientId = createRecipient();
        String circle = "/api/v1/care-recipients/" + recipientId;
        alerts = circle + "/alerts";
        String ana = JsonPath.read(body(as(ANA, get(circle + "/members"), null)), "$[0].id");
        String luis = JsonPath.read(body(as(ANA, post(circle + "/members"), """
                {"email": "luis@example.com", "role": "FAMILY"}""")), "$.id");
        as(ANA, put(circle + "/emergency-contacts"), """
                {"memberIds": ["%s", "%s"]}""".formatted(luis, ana)).andExpect(status().isOk());
    }

    @Test
    void raise_avisaPorPushATodosYPorSmsSoloAlPrimero() throws Exception {
        String id = UUID.randomUUID().toString();
        raise(recipientId, id).andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("ACTIVE"))
                .andExpect(jsonPath("$.nextEscalationAt").isNotEmpty())
                .andExpect(jsonPath("$.acknowledgements.length()").value(0));
        assertThat(deliveries(id)).containsExactlyInAnyOrder("PUSH " + LUIS, "PUSH " + ANA, "SMS " + LUIS);
    }

    @Test
    void raise_repetidaConElMismoId_noDuplicaNiReiniciaLaAlerta() throws Exception {
        String id = UUID.randomUUID().toString();
        raise(recipientId, id).andExpect(status().isCreated());
        as(LUIS, put(alerts + "/" + id + "/acknowledgement"), null).andExpect(status().isOk());

        raise(recipientId, id).andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("ACKNOWLEDGED"));
        assertThat(deliveries(id)).hasSize(3);

        raise(createRecipient(), id).andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("ID_CONFLICT"));
    }

    @Test
    void raise_reintentosSimultaneos_todosRespondenBienYHayUnaSolaAlerta() throws Exception {
        String id = UUID.randomUUID().toString();
        List<Future<Integer>> results = new ArrayList<>();
        try (ExecutorService pool = Executors.newFixedThreadPool(8)) {
            for (int i = 0; i < 8; i++) {
                results.add(pool.submit(() -> raise(recipientId, id).andReturn().getResponse().getStatus()));
            }
        }
        for (Future<Integer> result : results) {
            assertThat(result.get()).isEqualTo(201);
        }
        assertThat(deliveries(id)).hasSize(3);
    }

    @Test
    void escalate_sinRespuesta_avisaAlSiguienteUnaSolaVez() throws Exception {
        String id = UUID.randomUUID().toString();
        raise(recipientId, id);

        escalation.escalate(UUID.fromString(id));                    // todavía no toca
        assertThat(deliveries(id)).doesNotContain("SMS " + ANA);

        makeDue(id);
        assertThat(escalation.findPending()).contains(UUID.fromString(id));
        escalation.escalate(UUID.fromString(id));
        escalation.escalate(UUID.fromString(id));                    // repetido: no hace nada
        assertThat(deliveries(id)).hasSize(4).contains("SMS " + ANA);
        assertThat(secondsToNextNotice(id)).isBetween(290L, 300L);   // terminó la ronda: espera 5 minutos
    }

    @Test
    void escalate_sinRespuesta_repiteTresRondasConSmsYSigueSoloConPush() throws Exception {
        String id = UUID.randomUUID().toString();
        raise(recipientId, id);
        assertThat(secondsToNextNotice(id)).isBetween(110L, 120L);
        for (int step = 0; step < 7; step++) {       // 5 pasos para terminar 3 rondas y 2 rondas más
            makeDue(id);
            escalation.escalate(UUID.fromString(id));
        }

        assertThat(deliveries(id)).filteredOn(notice -> notice.startsWith("SMS")).hasSize(6);
        assertThat(deliveries(id)).filteredOn(notice -> notice.startsWith("PUSH")).hasSize(10);
        assertThat(secondsToNextNotice(id)).isBetween(290L, 300L);   // nunca deja de insistir
        fromTablet(recipientId, get("/api/v1/alerts/" + id), null)
                .andExpect(jsonPath("$.round").value(5))
                .andExpect(jsonPath("$.deliveries.length()").value(4))
                .andExpect(jsonPath("$.deliveries[?(@.channel == 'SMS')].round",
                        org.hamcrest.Matchers.contains(3, 3)));
    }

    @Test
    void cancel_desdeLaTablet_detieneLosAvisosYAvisaUnaVezQueFueCancelada() throws Exception {
        String id = UUID.randomUUID().toString();
        raise(recipientId, id);
        as(LUIS, put(alerts + "/" + id + "/acknowledgement"), null).andExpect(status().isOk());

        String cancel = "/api/v1/alerts/" + id + "/cancellation";
        fromTablet(createRecipient(), put(cancel), null).andExpect(status().isNotFound());
        fromTablet(recipientId, put(cancel), null).andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELLED"))
                .andExpect(jsonPath("$.cancelledAt").isNotEmpty());
        fromTablet(recipientId, put(cancel), null).andExpect(status().isOk())
                .andExpect(jsonPath("$.deliveries[?(@.type == 'CANCELLATION')].accountId",
                        org.hamcrest.Matchers.containsInAnyOrder(LUIS, ANA)));

        // Un reintento atrasado del SOS no la vuelve a encender, y la familia ya no puede cambiarla.
        raise(recipientId, id).andExpect(jsonPath("$.status").value("CANCELLED"));
        as(ANA, put(alerts + "/" + id + "/resolution"), null).andExpect(jsonPath("$.status").value("CANCELLED"));
        as(ANA, put(alerts + "/" + id + "/acknowledgement"), null).andExpect(status().isConflict());
        assertThat(deliveries(id)).hasSize(3);
    }

    @Test
    void contactosDeEmergencia_masDeCinco_seRechazan() throws Exception {
        String ids = String.join("\",\"", java.util.stream.Stream.generate(() -> UUID.randomUUID().toString())
                .limit(6).toList());
        as(ANA, put("/api/v1/care-recipients/" + recipientId + "/emergency-contacts"),
                "{\"memberIds\": [\"" + ids + "\"]}").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"));
    }

    @Test
    void acknowledge_detieneElEscalamientoYEsIdempotente() throws Exception {
        String id = UUID.randomUUID().toString();
        raise(recipientId, id);
        makeDue(id);
        String ack = alerts + "/" + id + "/acknowledgement";
        as(LUIS, put(ack), null).andExpect(status().isOk()).andExpect(jsonPath("$.status").value("ACKNOWLEDGED"));
        as(LUIS, put(ack), null).andExpect(jsonPath("$.acknowledgements.length()").value(1));

        escalation.escalate(UUID.fromString(id));
        assertThat(deliveries(id)).hasSize(3);

        as(ANA, put(ack), null).andExpect(jsonPath("$.acknowledgements.length()").value(2));
        fromTablet(recipientId, get("/api/v1/alerts/" + id), null)
                .andExpect(jsonPath("$.acknowledgements[*].accountId").value(
                        org.hamcrest.Matchers.containsInAnyOrder(LUIS, ANA)));
    }

    @Test
    void resolve_conservaAQuienCerroYYaNoAceptaNuevasRespuestas() throws Exception {
        String id = UUID.randomUUID().toString();
        raise(recipientId, id);
        as(LUIS, put(alerts + "/" + id + "/acknowledgement"), null);
        as(LUIS, put(alerts + "/" + id + "/resolution"), null).andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("RESOLVED"));
        as(ANA, put(alerts + "/" + id + "/resolution"), null)
                .andExpect(jsonPath("$.resolution.accountId").value(LUIS));

        as(LUIS, put(alerts + "/" + id + "/acknowledgement"), null).andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("RESOLVED"));
        as(ANA, put(alerts + "/" + id + "/acknowledgement"), null).andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("ALERT_ALREADY_CLOSED"));
    }

    @Test
    void findAll_devuelveLaMasRecientePrimeroEIgnoraElOrdenDelCliente() throws Exception {
        String old = UUID.randomUUID().toString();
        String recent = UUID.randomUUID().toString();
        raise(recipientId, old);
        raise(recipientId, recent);
        jdbc.update("update alert set received_at = received_at - interval '1 day' where id = ?::uuid", old);

        as(ANA, get(alerts + "?size=1&sort=noExiste"), null).andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(2))
                .andExpect(jsonPath("$.content[0].id").value(recent));
    }

    @Test
    void accesos_ajenosOIncompletos_seRechazan() throws Exception {
        String id = UUID.randomUUID().toString();
        raise(recipientId, id);
        String other = createRecipient();

        fromTablet(other, get("/api/v1/alerts/" + id), null).andExpect(status().isNotFound());
        as(LUIS, get("/api/v1/care-recipients/" + other + "/alerts"), null).andExpect(status().isNotFound());
        as(ANA, put("/api/v1/care-recipients/" + other + "/alerts/" + id + "/acknowledgement"), null)
                .andExpect(status().isNotFound()).andExpect(jsonPath("$.code").value("ALERT_NOT_FOUND"));
        as(ANA, post("/api/v1/alerts"), alertBody(UUID.randomUUID().toString())).andExpect(status().isUnauthorized());
        raise(UUID.randomUUID().toString(), UUID.randomUUID().toString()).andExpect(status().isNotFound());
        fromTablet(recipientId, post("/api/v1/alerts"), "{}").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"));
    }

    @Test
    void raise_conRelojDeLaTabletAdelantado_noGuardaFechaFutura() throws Exception {
        String json = body(fromTablet(recipientId, post("/api/v1/alerts"), """
                {"id": "%s", "source": "VOICE", "createdOnDeviceAt": "2099-01-01T00:00:00Z"}"""
                .formatted(UUID.randomUUID())));
        assertThat((String) JsonPath.read(json, "$.createdOnDeviceAt"))
                .isEqualTo(JsonPath.read(json, "$.receivedAt"));
    }

    private void makeDue(String id) {
        jdbc.update("update alert set next_escalation_at = now() - interval '5 seconds' where id = ?::uuid", id);
    }

    private long secondsToNextNotice(String id) {
        return jdbc.queryForObject("""
                select extract(epoch from next_escalation_at - now())::bigint from alert where id = ?::uuid""",
                Long.class, id);
    }

    private List<String> deliveries(String id) {
        return jdbc.queryForList("select channel || ' ' || account_id from alert_delivery where alert_id = ?::uuid and type = 'SOS'",
                String.class, id);
    }

    private String createRecipient() throws Exception {
        return JsonPath.read(body(as(ANA, post("/api/v1/care-recipients"), """
                {"name": "Rosa", "timeZone": "America/Mexico_City"}""")), "$.id");
    }

    private ResultActions raise(String recipient, String id) throws Exception {
        return fromTablet(recipient, post("/api/v1/alerts"), alertBody(id));
    }

    private static String alertBody(String id) {
        return """
                {"id": "%s", "source": "BUTTON"}""".formatted(id);
    }

    private ResultActions fromTablet(String recipient, MockHttpServletRequestBuilder request, String body)
            throws Exception {
        return send(request.header("X-Dev-Device-Recipient-Id", recipient), body);
    }

    private ResultActions as(String account, MockHttpServletRequestBuilder request, String body) throws Exception {
        return send(request.header("X-Dev-Account-Id", account), body);
    }

    private ResultActions send(MockHttpServletRequestBuilder request, String body) throws Exception {
        if (body != null) {
            request.contentType(MediaType.APPLICATION_JSON).content(body);
        }
        return mvc.perform(request);
    }

    private static String body(ResultActions actions) throws Exception {
        return actions.andReturn().getResponse().getContentAsString();
    }
}
