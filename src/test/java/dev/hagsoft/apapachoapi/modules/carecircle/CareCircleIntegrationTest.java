package dev.hagsoft.apapachoapi.modules.carecircle;

import com.jayway.jsonpath.JsonPath;
import dev.hagsoft.apapachoapi.TestcontainersConfiguration;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Recorre el módulo completo, de HTTP a PostgreSQL real, con las cuentas ficticias de db/dev. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("dev")
@Import(TestcontainersConfiguration.class)
class CareCircleIntegrationTest {

    private static final String ANA = "00000000-0000-7000-8000-000000000001";
    private static final String LUIS = "00000000-0000-7000-8000-000000000002";
    private static final String BASE = "/api/v1/care-recipients";

    @Autowired
    private MockMvc mvc;

    @Test
    void circulo_flujoCompleto_guardaYRespetaPermisos() throws Exception {
        String recipient = BASE + "/" + createRecipient();

        // Luis todavía no pertenece al círculo: para él no existe.
        mvc.perform(as(LUIS, get(recipient))).andExpect(status().isNotFound());

        String luisMember = id(mvc.perform(json(ANA, post(recipient + "/members"), """
                        {"email": "LUIS@example.com", "role": "FAMILY"}"""))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("Luis (dev)"))
                .andReturn().getResponse().getContentAsString());

        mvc.perform(as(LUIS, get(recipient)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.myRole").value("FAMILY"));
        mvc.perform(json(LUIS, put(recipient), """
                        {"name": "Otra", "timeZone": "America/Mexico_City"}"""))
                .andExpect(status().isForbidden());

        // Intercambiar el orden prueba el UNIQUE diferido de escalation_order.
        String anaMember = JsonPath.read(mvc.perform(as(ANA, get(recipient + "/members")))
                .andReturn().getResponse().getContentAsString(), "$[0].id");
        setContacts(recipient, anaMember, luisMember);
        setContacts(recipient, luisMember, anaMember);
        mvc.perform(as(ANA, get(recipient + "/members")))
                .andExpect(jsonPath("$[0].id").value(luisMember))
                .andExpect(jsonPath("$[0].escalationOrder").value(1))
                .andExpect(jsonPath("$[1].escalationOrder").value(2));

        mvc.perform(as(ANA, delete(recipient + "/members/" + anaMember)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("LAST_ADMIN"));
        mvc.perform(as(ANA, delete(recipient + "/members/" + luisMember))).andExpect(status().isNoContent());
        mvc.perform(as(LUIS, get(recipient))).andExpect(status().isNotFound());
    }

    @Test
    void create_conZonaHorariaInvalida_devuelve400() throws Exception {
        mvc.perform(json(ANA, post(BASE), """
                        {"name": "Rosa", "timeZone": "Mexico/Nada"}"""))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_TIME_ZONE"));
    }

    @Test
    void update_porElAdministrador_guardaLosCambios() throws Exception {
        String recipient = BASE + "/" + createRecipient();
        mvc.perform(json(ANA, put(recipient), """
                        {"name": "Rosa María", "timeZone": "America/Tijuana", "referenceAddress": " "}"""))
                .andExpect(status().isOk());
        mvc.perform(as(ANA, get(recipient)))
                .andExpect(jsonPath("$.name").value("Rosa María"))
                .andExpect(jsonPath("$.timeZone").value("America/Tijuana"))
                .andExpect(jsonPath("$.referenceAddress").isEmpty());
    }

    @Test
    void findMine_sinEncabezadoOConCuentaInexistente_devuelve401() throws Exception {
        mvc.perform(get(BASE)).andExpect(status().isUnauthorized());
        mvc.perform(as("no-es-uuid", get(BASE))).andExpect(status().isUnauthorized());
        mvc.perform(as("00000000-0000-7000-8000-0000000000ff", get(BASE))).andExpect(status().isUnauthorized());
    }

    private String createRecipient() throws Exception {
        return id(mvc.perform(json(ANA, post(BASE), """
                        {"name": "Rosa", "timeZone": "America/Mexico_City"}"""))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString());
    }

    private void setContacts(String recipient, String first, String second) throws Exception {
        mvc.perform(json(ANA, put(recipient + "/emergency-contacts"),
                        "{\"memberIds\": [\"%s\", \"%s\"]}".formatted(first, second)))
                .andExpect(status().isOk());
    }

    private static MockHttpServletRequestBuilder as(String account, MockHttpServletRequestBuilder request) {
        return request.header("X-Dev-Account-Id", account);
    }

    private static MockHttpServletRequestBuilder json(String account, MockHttpServletRequestBuilder request,
                                                      String body) {
        return as(account, request).contentType(MediaType.APPLICATION_JSON).content(body);
    }

    private static String id(String json) {
        return JsonPath.read(json, "$.id");
    }
}
