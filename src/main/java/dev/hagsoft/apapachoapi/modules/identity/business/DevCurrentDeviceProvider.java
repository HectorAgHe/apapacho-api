package dev.hagsoft.apapachoapi.modules.identity.business;

import dev.hagsoft.apapachoapi.shared.error.ApiException;
import dev.hagsoft.apapachoapi.shared.error.ErrorCode;
import dev.hagsoft.apapachoapi.shared.security.CurrentDeviceProvider;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.util.UUID;

/**
 * Dispositivo simulado, SOLO para desarrollo: "soy la tablet del adulto mayor X-Dev-Device-Recipient-Id".
 * Si ese adulto mayor no existe, lo detecta el servicio que lo usa.
 */
@Component
@Profile("dev")
@RequiredArgsConstructor
public class DevCurrentDeviceProvider implements CurrentDeviceProvider {

    static final String HEADER = "X-Dev-Device-Recipient-Id";

    private final HttpServletRequest request;

    @Override
    public UUID currentRecipientId() {
        String header = request.getHeader(HEADER);
        try {
            if (header != null) {
                return UUID.fromString(header.strip());
            }
        } catch (IllegalArgumentException ex) {
            // Mal escrito: se responde igual que si faltara.
        }
        throw new ApiException(ErrorCode.UNAUTHORIZED,
                "Falta el encabezado " + HEADER + " o no tiene formato UUID.");
    }
}
