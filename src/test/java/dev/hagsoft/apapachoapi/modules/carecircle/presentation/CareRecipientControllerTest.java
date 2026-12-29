package dev.hagsoft.apapachoapi.modules.carecircle.presentation;

import dev.hagsoft.apapachoapi.modules.carecircle.business.CareRecipientService;
import dev.hagsoft.apapachoapi.modules.carecircle.business.dto.CareRecipientResponse;
import dev.hagsoft.apapachoapi.modules.carecircle.data.CareRole;
import dev.hagsoft.apapachoapi.shared.error.ApiException;
import dev.hagsoft.apapachoapi.shared.error.ErrorCode;
import dev.hagsoft.apapachoapi.shared.security.CurrentAccountProvider;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Solo la capa HTTP: rutas, validación y códigos. El servicio es simulado. */
@WebMvcTest(CareRecipientController.class)
class CareRecipientControllerTest {

    private static final UUID ACCOUNT = UUID.randomUUID();

    @Autowired
    private MockMvc mvc;
    @MockitoBean
    private CareRecipientService service;
    @MockitoBean
    private CurrentAccountProvider currentAccount;

    @Test
    void create_conDatosValidos_devuelve201() throws Exception {
        when(currentAccount.currentAccountId()).thenReturn(ACCOUNT);
        when(service.create(eq(ACCOUNT), any())).thenReturn(new CareRecipientResponse(
                UUID.randomUUID(), "Rosa", "America/Mexico_City", null, CareRole.ADMIN));

        mvc.perform(post("/api/v1/care-recipients").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name": "Rosa", "timeZone": "America/Mexico_City"}"""))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.myRole").value("ADMIN"));
    }

    @Test
    void create_sinNombre_devuelve400ConElCampo() throws Exception {
        mvc.perform(post("/api/v1/care-recipients").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"timeZone": "America/Mexico_City"}"""))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.errors[0].field").value("name"));
        verifyNoInteractions(service);
    }

    @Test
    void findMine_sinAutenticar_devuelve401() throws Exception {
        when(currentAccount.currentAccountId())
                .thenThrow(new ApiException(ErrorCode.UNAUTHORIZED, "Inicia sesión para continuar."));

        mvc.perform(get("/api/v1/care-recipients"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));
    }
}
