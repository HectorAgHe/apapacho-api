package dev.hagsoft.apapachoapi.modules.carecircle.business;

import dev.hagsoft.apapachoapi.modules.carecircle.data.CareMembership;
import dev.hagsoft.apapachoapi.modules.carecircle.data.CareMembershipRepository;
import dev.hagsoft.apapachoapi.shared.error.ApiException;
import dev.hagsoft.apapachoapi.shared.error.ErrorCode;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

/**
 * Responde "¿esta cuenta puede ver o administrar a este adulto mayor?".
 * Los demás módulos (agenda, contactos, alertas) usan los métodos públicos antes de cada operación.
 */
@Service
@RequiredArgsConstructor
public class CareAccessService {

    private final CareMembershipRepository membershipRepository;

    @Transactional(readOnly = true)
    public void requireMember(UUID recipientId, UUID accountId) {
        membership(recipientId, accountId);
    }

    @Transactional(readOnly = true)
    public void requireAdmin(UUID recipientId, UUID accountId) {
        adminMembership(recipientId, accountId);
    }

    /**
     * Si no es miembro respondemos 404, igual que si no existiera: un 403 le confirmaría a un
     * extraño que ese adulto mayor sí está registrado.
     */
    CareMembership membership(UUID recipientId, UUID accountId) {
        return membershipRepository.findByRecipientIdAndAccountId(recipientId, accountId)
                .orElseThrow(CareAccessService::recipientNotFound);
    }

    CareMembership adminMembership(UUID recipientId, UUID accountId) {
        CareMembership membership = membership(recipientId, accountId);
        if (!membership.isAdmin()) {
            throw new ApiException(ErrorCode.FORBIDDEN, "Solo un administrador del círculo puede hacer esto.");
        }
        return membership;
    }

    static ApiException recipientNotFound() {
        return new ApiException(ErrorCode.RECIPIENT_NOT_FOUND, "No encontramos a ese adulto mayor.");
    }
}
