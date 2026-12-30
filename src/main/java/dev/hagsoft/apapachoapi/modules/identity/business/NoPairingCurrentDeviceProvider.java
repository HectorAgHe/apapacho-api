package dev.hagsoft.apapachoapi.modules.identity.business;

import dev.hagsoft.apapachoapi.shared.error.ApiException;
import dev.hagsoft.apapachoapi.shared.error.ErrorCode;
import dev.hagsoft.apapachoapi.shared.security.CurrentDeviceProvider;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.util.UUID;

/** Fuera de dev todavía no hay vinculación, así que ningún dispositivo está autorizado y todo responde 401. */
@Component
@Profile("!dev")
public class NoPairingCurrentDeviceProvider implements CurrentDeviceProvider {

    @Override
    public UUID currentRecipientId() {
        throw new ApiException(ErrorCode.UNAUTHORIZED, "Vincula el dispositivo para continuar.");
    }
}
