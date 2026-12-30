package dev.hagsoft.apapachoapi.modules.communication.presentation;

import dev.hagsoft.apapachoapi.modules.communication.business.ContactPhotoService;
import dev.hagsoft.apapachoapi.modules.communication.business.ContactService;
import dev.hagsoft.apapachoapi.shared.security.CurrentAccountProvider;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.UUID;

import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ContactController.class)
class ContactControllerTest {

    @Autowired
    private MockMvc mvc;
    @MockitoBean
    private ContactService service;
    @MockitoBean
    private ContactPhotoService photoService;
    @MockitoBean
    private CurrentAccountProvider currentAccount;

    @ParameterizedTest
    @CsvSource({
            "5512345678,    https://meet.google.com/abc-defg-hij, phone",
            "+52 55 1234,   https://meet.google.com/abc-defg-hij, phone",
            "+525512345678, https://otro-sitio.com/abc,           meetUrl",
            "+525512345678, https://meet.google.com.malo.com/a,   meetUrl"
    })
    void create_conFormatoInvalido_devuelve400ConElCampo(String phone, String meetUrl, String field) throws Exception {
        mvc.perform(post("/api/v1/care-recipients/{id}/contacts", UUID.randomUUID())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"id": "%s", "name": "Sofía", "phone": "%s", "videoChannel": "MEET", "meetUrl": "%s"}"""
                                .formatted(UUID.randomUUID(), phone, meetUrl)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.length()").value(1))
                .andExpect(jsonPath("$.errors[0].field").value(field));
        verifyNoInteractions(service);
    }
}
