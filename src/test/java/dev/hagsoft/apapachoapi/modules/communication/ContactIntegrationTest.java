package dev.hagsoft.apapachoapi.modules.communication;

import com.jayway.jsonpath.JsonPath;
import dev.hagsoft.apapachoapi.TestcontainersConfiguration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.AbstractMockHttpServletRequestBuilder;

import java.nio.file.Path;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Contactos de HTTP a PostgreSQL real, con las fotos en una carpeta temporal. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("dev")
@Import(TestcontainersConfiguration.class)
class ContactIntegrationTest {

    private static final String ANA = "00000000-0000-7000-8000-000000000001";
    private static final String LUIS = "00000000-0000-7000-8000-000000000002";
    private static final byte[] JPG = {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, 1, 2, 3};

    @TempDir
    static Path photos;

    @DynamicPropertySource
    static void photosDir(DynamicPropertyRegistry registry) {
        registry.add("apapacho.photos.dir", photos::toString);
    }

    @Autowired
    private MockMvc mvc;
    @Autowired
    private JdbcTemplate jdbc;

    private String contacts;

    @BeforeEach
    void createRecipient() throws Exception {
        String json = body(json(ANA, post("/api/v1/care-recipients"), """
                {"name": "Rosa", "timeZone": "America/Mexico_City"}""").andExpect(status().isCreated()));
        contacts = "/api/v1/care-recipients/" + JsonPath.read(json, "$.id") + "/contacts";
    }

    @Test
    void contactos_crearEditarOrdenarYBorrar_subeSyncVersionEnCadaCambio() throws Exception {
        String sofia = create("Sofía");
        String pedro = create("Pedro");
        long afterCreate = syncVersion(sofia);

        json(ANA, put(contacts + "/" + sofia), """
                {"name": "Sofi", "phone": "+525512345678", "videoChannel": "MEET",
                 "meetUrl": "https://meet.google.com/abc-defg-hij"}""")
                .andExpect(status().isOk());
        assertThat(syncVersion(sofia)).isGreaterThan(afterCreate);

        json(ANA, put(contacts + "/order"), "{\"contactIds\": [\"%s\", \"%s\"]}".formatted(pedro, sofia))
                .andExpect(status().isOk());
        send(ANA, get(contacts))
                .andExpect(jsonPath("$[0].name").value("Pedro"))
                .andExpect(jsonPath("$[1].name").value("Sofi"))
                .andExpect(jsonPath("$[1].videoChannel").value("MEET"));

        long beforeDelete = syncVersion(pedro);
        send(ANA, delete(contacts + "/" + pedro)).andExpect(status().isNoContent());
        send(ANA, get(contacts)).andExpect(jsonPath("$.length()").value(1));
        assertThat(syncVersion(pedro)).isGreaterThan(beforeDelete);
    }

    @Test
    void foto_subirReemplazarYQuitar_noDejaArchivosSueltos() throws Exception {
        String photo = contacts + "/" + create("Sofía") + "/photo";
        send(ANA, get(photo)).andExpect(status().isNotFound());

        String first = JsonPath.read(body(upload(photo, JPG).andExpect(status().isOk())), "$.photoKey");
        String second = JsonPath.read(body(upload(photo, JPG).andExpect(status().isOk())), "$.photoKey");
        assertThat(photos.resolve(first)).doesNotExist();
        assertThat(photos.resolve(second)).exists();
        send(ANA, get(photo))
                .andExpect(content().contentType(MediaType.IMAGE_JPEG))
                .andExpect(content().bytes(JPG));

        upload(photo, "<html>".getBytes()).andExpect(status().isUnsupportedMediaType());
        send(ANA, delete(photo)).andExpect(status().isNoContent());
        assertThat(photos.resolve(second)).doesNotExist();
    }

    @Test
    void contactos_deUnCirculoAjeno_devuelve404() throws Exception {
        String sofia = create("Sofía");
        send(LUIS, get(contacts)).andExpect(status().isNotFound());
        send(LUIS, get(contacts + "/" + sofia + "/photo")).andExpect(status().isNotFound());
        send(LUIS, delete(contacts + "/" + sofia)).andExpect(status().isNotFound());
    }

    private String create(String name) throws Exception {
        String id = UUID.randomUUID().toString();
        json(ANA, post(contacts), """
                {"id": "%s", "name": "%s", "phone": "+525512345678", "videoChannel": "WHATSAPP"}"""
                .formatted(id, name)).andExpect(status().isCreated());
        return id;
    }

    private long syncVersion(String id) {
        return jdbc.queryForObject("select sync_version from contact where id = ?", Long.class, UUID.fromString(id));
    }

    private ResultActions upload(String url, byte[] content) throws Exception {
        return send(ANA, multipart(HttpMethod.PUT, url).file(new MockMultipartFile("file", content)));
    }

    private ResultActions json(String account, AbstractMockHttpServletRequestBuilder<?> request, String body)
            throws Exception {
        return send(account, request.contentType(MediaType.APPLICATION_JSON).content(body));
    }

    private ResultActions send(String account, AbstractMockHttpServletRequestBuilder<?> request) throws Exception {
        return mvc.perform(request.header("X-Dev-Account-Id", account));
    }

    private static String body(ResultActions actions) throws Exception {
        return actions.andReturn().getResponse().getContentAsString();
    }
}
