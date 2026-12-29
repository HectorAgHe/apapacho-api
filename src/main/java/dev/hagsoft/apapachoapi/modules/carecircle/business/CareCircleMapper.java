package dev.hagsoft.apapachoapi.modules.carecircle.business;

import dev.hagsoft.apapachoapi.modules.carecircle.business.dto.CareRecipientResponse;
import dev.hagsoft.apapachoapi.modules.carecircle.business.dto.MemberResponse;
import dev.hagsoft.apapachoapi.modules.carecircle.data.CareMembership;
import dev.hagsoft.apapachoapi.modules.carecircle.data.CareRecipient;
import dev.hagsoft.apapachoapi.modules.carecircle.data.CareRole;

/** Convierte entidades en DTOs. Las entidades nunca salen de esta capa. */
final class CareCircleMapper {

    private CareCircleMapper() {
    }

    static CareRecipientResponse toResponse(CareRecipient recipient, CareRole myRole) {
        return new CareRecipientResponse(
                recipient.getId(),
                recipient.getName(),
                recipient.getTimeZone(),
                recipient.getReferenceAddress(),
                myRole);
    }

    static MemberResponse toResponse(CareMembership membership, String accountName) {
        return new MemberResponse(
                membership.getId(),
                membership.getAccountId(),
                accountName,
                membership.getRole(),
                membership.isEmergencyContact(),
                membership.getEscalationOrder());
    }
}
