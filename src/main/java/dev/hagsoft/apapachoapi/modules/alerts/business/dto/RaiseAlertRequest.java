package dev.hagsoft.apapachoapi.modules.alerts.business.dto;

import dev.hagsoft.apapachoapi.modules.alerts.data.AlertSource;
import jakarta.validation.constraints.NotNull;

import java.time.Instant;
import java.util.UUID;

/**
 * El id lo genera la tablet una sola vez por petición de ayuda y lo repite en cada reintento.
 * No incluye al adulto mayor: ese dato sale de la tablet que hace la petición.
 *
 * @param createdOnDeviceAt cuándo pidió ayuda; si falta, se usa la hora del servidor
 */
public record RaiseAlertRequest(
        @NotNull UUID id,
        @NotNull AlertSource source,
        Instant createdOnDeviceAt
) {
}
