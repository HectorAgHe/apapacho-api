package dev.hagsoft.apapachoapi.modules.carecircle.business;

import dev.hagsoft.apapachoapi.modules.carecircle.business.dto.AddMemberRequest;
import dev.hagsoft.apapachoapi.modules.carecircle.business.dto.EmergencyContactsRequest;
import dev.hagsoft.apapachoapi.modules.carecircle.business.dto.MemberResponse;
import dev.hagsoft.apapachoapi.modules.carecircle.business.dto.UpdateMemberRoleRequest;
import dev.hagsoft.apapachoapi.modules.carecircle.data.CareMembership;
import dev.hagsoft.apapachoapi.modules.carecircle.data.CareMembershipRepository;
import dev.hagsoft.apapachoapi.modules.carecircle.data.CareRecipient;
import dev.hagsoft.apapachoapi.modules.carecircle.data.CareRecipientRepository;
import dev.hagsoft.apapachoapi.modules.carecircle.data.CareRole;
import dev.hagsoft.apapachoapi.modules.identity.business.AccountService;
import dev.hagsoft.apapachoapi.modules.identity.business.dto.AccountSummary;
import dev.hagsoft.apapachoapi.shared.error.ApiException;
import dev.hagsoft.apapachoapi.shared.error.ErrorCode;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Miembros del círculo, roles y contactos de emergencia.
 *
 * <p>Dos reglas se cumplen siempre: el círculo tiene al menos un administrador y al menos un
 * contacto de emergencia (sin él, un SOS no le llegaría a nadie).</p>
 */
@Service
@RequiredArgsConstructor
public class CareMemberService {

    private final CareRecipientRepository recipientRepository;
    private final CareMembershipRepository membershipRepository;
    private final CareAccessService access;
    private final AccountService accountService;

    @Transactional(readOnly = true)
    public List<MemberResponse> findAll(UUID recipientId, UUID accountId) {
        access.requireMember(recipientId, accountId);
        return toResponses(membershipRepository.findCircle(recipientId));
    }

    @Transactional
    public MemberResponse add(UUID recipientId, UUID accountId, AddMemberRequest request) {
        CareRecipient recipient = lockCircle(recipientId);
        access.requireAdmin(recipientId, accountId);

        AccountSummary account = accountService.findByEmail(request.email())
                .orElseThrow(() -> new ApiException(ErrorCode.ACCOUNT_NOT_FOUND,
                        "No hay una cuenta con ese correo."));
        if (membershipRepository.findByRecipientIdAndAccountId(recipientId, account.id()).isPresent()) {
            throw new ApiException(ErrorCode.ALREADY_MEMBER, "Esa persona ya está en el círculo.");
        }

        CareMembership membership = membershipRepository.save(
                new CareMembership(UUID.randomUUID(), recipient, account.id(), request.role()));
        return CareCircleMapper.toResponse(membership, account.name());
    }

    @Transactional
    public MemberResponse updateRole(UUID recipientId, UUID memberId, UUID accountId,
                                     UpdateMemberRoleRequest request) {
        lockCircle(recipientId);
        access.requireAdmin(recipientId, accountId);

        List<CareMembership> circle = membershipRepository.findCircle(recipientId);
        CareMembership member = findMember(circle, memberId);
        if (request.role() != CareRole.ADMIN) {
            requireAnotherAdmin(circle, member);
        }
        member.setRole(request.role());
        return toResponses(List.of(member)).getFirst();
    }

    /** Un administrador puede sacar a cualquiera; los demás solo pueden salirse ellos mismos. */
    @Transactional
    public void remove(UUID recipientId, UUID memberId, UUID accountId) {
        lockCircle(recipientId);
        CareMembership requester = access.membership(recipientId, accountId);
        if (!requester.getId().equals(memberId)) {
            access.requireAdmin(recipientId, accountId);
        }

        List<CareMembership> circle = membershipRepository.findCircle(recipientId);
        CareMembership member = findMember(circle, memberId);
        requireAnotherAdmin(circle, member);
        requireAnotherEmergencyContact(circle, member);
        membershipRepository.delete(member);
    }

    /** Reemplaza la lista completa de contactos de emergencia. */
    @Transactional
    public List<MemberResponse> replaceEmergencyContacts(UUID recipientId, UUID accountId,
                                                         EmergencyContactsRequest request) {
        lockCircle(recipientId);
        access.requireAdmin(recipientId, accountId);

        List<UUID> memberIds = request.memberIds();
        if (new HashSet<>(memberIds).size() != memberIds.size()) {
            throw new ApiException(ErrorCode.VALIDATION_FAILED, "La lista tiene personas repetidas.");
        }

        List<CareMembership> circle = membershipRepository.findCircle(recipientId);
        // Primero se comprueba que todos existan; solo después se modifica.
        List<CareMembership> contacts = memberIds.stream().map(id -> findMember(circle, id)).toList();

        circle.forEach(CareMembership::removeFromEmergencyContacts);
        for (int i = 0; i < contacts.size(); i++) {
            contacts.get(i).makeEmergencyContact(i + 1);
        }
        return toResponses(contacts);
    }

    private CareRecipient lockCircle(UUID recipientId) {
        return recipientRepository.findByIdForUpdate(recipientId)
                .orElseThrow(CareAccessService::recipientNotFound);
    }

    private static CareMembership findMember(List<CareMembership> circle, UUID memberId) {
        return circle.stream()
                .filter(member -> member.getId().equals(memberId))
                .findFirst()
                .orElseThrow(() -> new ApiException(ErrorCode.MEMBER_NOT_FOUND,
                        "Esa persona no está en el círculo."));
    }

    private static void requireAnotherAdmin(List<CareMembership> circle, CareMembership member) {
        if (member.isAdmin() && circle.stream().filter(CareMembership::isAdmin).count() == 1) {
            throw new ApiException(ErrorCode.LAST_ADMIN, "El círculo debe tener al menos un administrador.");
        }
    }

    private static void requireAnotherEmergencyContact(List<CareMembership> circle, CareMembership member) {
        if (member.isEmergencyContact()
                && circle.stream().filter(CareMembership::isEmergencyContact).count() == 1) {
            throw new ApiException(ErrorCode.LAST_EMERGENCY_CONTACT,
                    "Asigna otro contacto de emergencia antes de quitar a esta persona.");
        }
    }

    private List<MemberResponse> toResponses(List<CareMembership> memberships) {
        Map<UUID, AccountSummary> accounts = accountService.findSummaries(
                memberships.stream().map(CareMembership::getAccountId).toList());
        return memberships.stream()
                .map(m -> CareCircleMapper.toResponse(m, accounts.get(m.getAccountId()).name()))
                .toList();
    }
}
