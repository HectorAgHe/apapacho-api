package dev.hagsoft.apapachoapi.modules.carecircle.business;

import dev.hagsoft.apapachoapi.modules.carecircle.business.dto.CareRecipientResponse;
import dev.hagsoft.apapachoapi.modules.carecircle.business.dto.SaveCareRecipientRequest;
import dev.hagsoft.apapachoapi.modules.carecircle.data.CareMembership;
import dev.hagsoft.apapachoapi.modules.carecircle.data.CareMembershipRepository;
import dev.hagsoft.apapachoapi.modules.carecircle.data.CareRecipient;
import dev.hagsoft.apapachoapi.modules.carecircle.data.CareRecipientRepository;
import dev.hagsoft.apapachoapi.modules.carecircle.data.CareRole;
import dev.hagsoft.apapachoapi.shared.error.ApiException;
import dev.hagsoft.apapachoapi.shared.error.ErrorCode;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.ZoneId;
import java.util.List;
import java.util.UUID;

/** Alta, consulta y edición del adulto mayor. */
@Service
@RequiredArgsConstructor
public class CareRecipientService {

    private final CareRecipientRepository recipientRepository;
    private final CareMembershipRepository membershipRepository;
    private final CareAccessService access;

    /**
     * Crea al adulto mayor y, en la misma transacción, mete a quien lo registra como administrador y
     * primer contacto de emergencia. Si algo falla no se guarda nada: nunca queda un círculo vacío.
     */
    @Transactional
    public CareRecipientResponse create(UUID accountId, SaveCareRecipientRequest request) {
        requireValidTimeZone(request.timeZone());

        CareRecipient recipient = recipientRepository.save(new CareRecipient(
                UUID.randomUUID(),
                request.name().strip(),
                request.timeZone(),
                blankToNull(request.referenceAddress()),
                accountId));

        CareMembership creator = new CareMembership(UUID.randomUUID(), recipient, accountId, CareRole.ADMIN);
        creator.makeEmergencyContact(1);
        membershipRepository.save(creator);

        return CareCircleMapper.toResponse(recipient, creator.getRole());
    }

    /** Los adultos mayores en cuyo círculo está la cuenta. */
    @Transactional(readOnly = true)
    public List<CareRecipientResponse> findMine(UUID accountId) {
        return membershipRepository.findByAccountIdOrderByCreatedAt(accountId).stream()
                .map(membership -> CareCircleMapper.toResponse(membership.getRecipient(), membership.getRole()))
                .toList();
    }

    @Transactional(readOnly = true)
    public CareRecipientResponse findOne(UUID recipientId, UUID accountId) {
        CareMembership membership = access.membership(recipientId, accountId);
        return CareCircleMapper.toResponse(membership.getRecipient(), membership.getRole());
    }

    /**
     * No hace falta llamar a save(): dentro de la transacción Hibernate detecta los campos que
     * cambiaron y hace el UPDATE al terminar.
     */
    @Transactional
    public CareRecipientResponse update(UUID recipientId, UUID accountId, SaveCareRecipientRequest request) {
        CareMembership membership = access.adminMembership(recipientId, accountId);
        requireValidTimeZone(request.timeZone());

        CareRecipient recipient = membership.getRecipient();
        recipient.setName(request.name().strip());
        recipient.setTimeZone(request.timeZone());
        recipient.setReferenceAddress(blankToNull(request.referenceAddress()));
        return CareCircleMapper.toResponse(recipient, membership.getRole());
    }

    /** De esta zona dependen los recordatorios, así que solo aceptamos nombres IANA que Java conozca. */
    private static void requireValidTimeZone(String timeZone) {
        if (!ZoneId.getAvailableZoneIds().contains(timeZone)) {
            throw new ApiException(ErrorCode.INVALID_TIME_ZONE,
                    "Zona horaria no válida. Ejemplo: America/Mexico_City.");
        }
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.strip();
    }
}
