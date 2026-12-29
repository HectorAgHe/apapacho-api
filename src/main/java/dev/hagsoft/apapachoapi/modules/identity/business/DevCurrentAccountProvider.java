package dev.hagsoft.apapachoapi.modules.identity.business;

import dev.hagsoft.apapachoapi.shared.error.ApiException;
import dev.hagsoft.apapachoapi.shared.error.ErrorCode;
import dev.hagsoft.apapachoapi.shared.security.CurrentAccountProvider;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.util.UUID;

/**
 * Usuario simulado, SOLO para desarrollo: cree lo que diga el encabezado X-Dev-Account-Id.
 *
 * <p>{@code @Profile("dev")} hace que Spring ni siquiera cree esta clase en otros perfiles.
 * El {@link HttpServletRequest} inyectado es un proxy que siempre apunta a la petición actual.</p>
 */
@Component
@Profile("dev")
@RequiredArgsConstructor
public class DevCurrentAccountProvider implements CurrentAccountProvider {

    static final String HEADER = "X-Dev-Account-Id";

    private final HttpServletRequest request;
    private final AccountService accountService;

    @Override
    public UUID currentAccountId() {
        UUID accountId = parse(request.getHeader(HEADER));
        if (!accountService.exists(accountId)) {
            throw unauthorized();
        }
        return accountId;
    }

    private static UUID parse(String header) {
        if (header == null) {
            throw unauthorized();
        }
        try {
            return UUID.fromString(header.strip());
        } catch (IllegalArgumentException ex) {
            throw unauthorized();
        }
    }

    private static ApiException unauthorized() {
        return new ApiException(ErrorCode.UNAUTHORIZED,
                "Falta el encabezado " + HEADER + " o no corresponde a una cuenta.");
    }
}
