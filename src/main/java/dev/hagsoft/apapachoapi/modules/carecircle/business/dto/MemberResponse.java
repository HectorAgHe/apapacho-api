package dev.hagsoft.apapachoapi.modules.carecircle.business.dto;

import dev.hagsoft.apapachoapi.modules.carecircle.data.CareRole;

import java.util.UUID;

/** escalationOrder es null si la persona no es contacto de emergencia. */
public record MemberResponse(
        UUID id,
        UUID accountId,
        String name,
        CareRole role,
        boolean emergencyContact,
        Integer escalationOrder
) {
}
