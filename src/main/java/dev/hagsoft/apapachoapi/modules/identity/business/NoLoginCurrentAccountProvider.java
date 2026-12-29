package dev.hagsoft.apapachoapi.modules.identity.business;

import dev.hagsoft.apapachoapi.shared.error.ApiException;
import dev.hagsoft.apapachoapi.shared.error.ErrorCode;
import dev.hagsoft.apapachoapi.shared.security.CurrentAccountProvider;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.util.UUID;

/**
 * Fuera de dev todavía no hay login, así que nadie está autenticado y todo responde 401.
 * Se reemplaza por la implementación con JWT al construir identity.
 */
@Component
@Profile("!dev")
public class NoLoginCurrentAccountProvider implements CurrentAccountProvider {

    @Override
    public UUID currentAccountId() {
        throw new ApiException(ErrorCode.UNAUTHORIZED, "Inicia sesión para continuar.");
    }
}
