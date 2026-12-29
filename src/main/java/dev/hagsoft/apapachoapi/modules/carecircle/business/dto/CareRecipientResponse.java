package dev.hagsoft.apapachoapi.modules.carecircle.business.dto;

import dev.hagsoft.apapachoapi.modules.carecircle.data.CareRole;

import java.util.UUID;

/** myRole le dice a la app Care qué botones mostrar a quien consulta. */
public record CareRecipientResponse(
        UUID id,
        String name,
        String timeZone,
        String referenceAddress,
        CareRole myRole
) {
}
