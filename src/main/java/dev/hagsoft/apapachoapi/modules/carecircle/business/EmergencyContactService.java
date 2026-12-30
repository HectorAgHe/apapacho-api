package dev.hagsoft.apapachoapi.modules.carecircle.business;

import dev.hagsoft.apapachoapi.modules.carecircle.data.CareMembership;
import dev.hagsoft.apapachoapi.modules.carecircle.data.CareMembershipRepository;
import dev.hagsoft.apapachoapi.modules.carecircle.data.CareRecipientRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

/** Le dice al módulo alerts a quién avisar, en orden. No revisa permisos: el SOS no lo pide una cuenta. */
@Service
@RequiredArgsConstructor
public class EmergencyContactService {

    private final CareRecipientRepository recipientRepository;
    private final CareMembershipRepository membershipRepository;

    /** Cuentas de los contactos de emergencia; la primera es la primera a la que se avisa. */
    @Transactional(readOnly = true)
    public List<UUID> findAccountIds(UUID recipientId) {
        return membershipRepository.findCircle(recipientId).stream()
                .filter(CareMembership::isEmergencyContact)
                .map(CareMembership::getAccountId)
                .toList();
    }

    /** Igual, pero bloquea el círculo hasta terminar la transacción de quien llama. */
    @Transactional
    public List<UUID> findAccountIdsForUpdate(UUID recipientId) {
        recipientRepository.findByIdForUpdate(recipientId).orElseThrow(CareAccessService::recipientNotFound);
        return findAccountIds(recipientId);
    }
}
