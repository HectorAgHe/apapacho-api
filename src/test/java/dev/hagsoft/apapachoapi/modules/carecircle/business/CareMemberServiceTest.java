package dev.hagsoft.apapachoapi.modules.carecircle.business;

import dev.hagsoft.apapachoapi.modules.carecircle.business.dto.AddMemberRequest;
import dev.hagsoft.apapachoapi.modules.carecircle.business.dto.EmergencyContactsRequest;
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
import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Reglas del círculo, con repositorios simulados (sin Spring ni base de datos). */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class CareMemberServiceTest {

    private static final UUID ANA = UUID.randomUUID();
    private static final UUID LUIS = UUID.randomUUID();

    @Mock
    private CareRecipientRepository recipientRepository;
    @Mock
    private CareMembershipRepository membershipRepository;
    @Mock
    private AccountService accountService;

    private CareMemberService service;
    private UUID recipientId;
    private CareMembership ana;
    private CareMembership luis;

    @BeforeEach
    void setUp() {
        service = new CareMemberService(recipientRepository, membershipRepository,
                new CareAccessService(membershipRepository), accountService);

        CareRecipient rosa = new CareRecipient(UUID.randomUUID(), "Rosa", "America/Mexico_City", null, ANA);
        recipientId = rosa.getId();
        ana = new CareMembership(UUID.randomUUID(), rosa, ANA, CareRole.ADMIN);
        ana.makeEmergencyContact(1);
        luis = new CareMembership(UUID.randomUUID(), rosa, LUIS, CareRole.FAMILY);

        when(recipientRepository.findByIdForUpdate(recipientId)).thenReturn(Optional.of(rosa));
        when(membershipRepository.findByRecipientIdAndAccountId(recipientId, ANA)).thenReturn(Optional.of(ana));
        when(membershipRepository.findByRecipientIdAndAccountId(recipientId, LUIS)).thenReturn(Optional.of(luis));
        when(membershipRepository.findCircle(recipientId)).thenReturn(List.of(ana, luis));
        when(accountService.findSummaries(any())).thenReturn(Map.of(
                ANA, new AccountSummary(ANA, "Ana"), LUIS, new AccountSummary(LUIS, "Luis")));
    }

    @Test
    void findAll_siNoEsMiembro_respondeRecipientNotFound() {
        assertFails(ErrorCode.RECIPIENT_NOT_FOUND, () -> service.findAll(recipientId, UUID.randomUUID()));
    }

    @Test
    void add_siNoEsAdministrador_respondeForbidden() {
        assertFails(ErrorCode.FORBIDDEN,
                () -> service.add(recipientId, LUIS, new AddMemberRequest("x@example.com", CareRole.FAMILY)));
    }

    @Test
    void add_siElCorreoNoTieneCuenta_respondeAccountNotFound() {
        when(accountService.findByEmail("x@example.com")).thenReturn(Optional.empty());
        assertFails(ErrorCode.ACCOUNT_NOT_FOUND,
                () -> service.add(recipientId, ANA, new AddMemberRequest("x@example.com", CareRole.FAMILY)));
    }

    @Test
    void add_siYaEstaEnElCirculo_respondeAlreadyMember() {
        when(accountService.findByEmail("luis@example.com"))
                .thenReturn(Optional.of(new AccountSummary(LUIS, "Luis")));
        assertFails(ErrorCode.ALREADY_MEMBER,
                () -> service.add(recipientId, ANA, new AddMemberRequest("luis@example.com", CareRole.FAMILY)));
    }

    @Test
    void updateRole_alUnicoAdministrador_respondeLastAdmin() {
        assertFails(ErrorCode.LAST_ADMIN, () -> service.updateRole(
                recipientId, ana.getId(), ANA, new UpdateMemberRoleRequest(CareRole.FAMILY)));
        assertThat(ana.getRole()).isEqualTo(CareRole.ADMIN);
    }

    @Test
    void remove_unFamiliarASiMismo_loSacaDelCirculo() {
        service.remove(recipientId, luis.getId(), LUIS);
        verify(membershipRepository).delete(luis);
    }

    @Test
    void remove_unFamiliarAOtro_respondeForbidden() {
        assertFails(ErrorCode.FORBIDDEN, () -> service.remove(recipientId, ana.getId(), LUIS));
        verify(membershipRepository, never()).delete(any());
    }

    @Test
    void remove_alUnicoContactoDeEmergencia_respondeLastEmergencyContact() {
        luis.setRole(CareRole.ADMIN);
        assertFails(ErrorCode.LAST_EMERGENCY_CONTACT, () -> service.remove(recipientId, ana.getId(), ANA));
        verify(membershipRepository, never()).delete(any());
    }

    @Test
    void replaceEmergencyContacts_conNuevaLista_asignaElOrdenYQuitaAlResto() {
        service.replaceEmergencyContacts(recipientId, ANA, new EmergencyContactsRequest(List.of(luis.getId())));
        assertThat(luis.getEscalationOrder()).isEqualTo(1);
        assertThat(ana.isEmergencyContact()).isFalse();
        assertThat(ana.getEscalationOrder()).isNull();
    }

    @Test
    void replaceEmergencyContacts_conAlguienAjeno_noCambiaNada() {
        assertFails(ErrorCode.MEMBER_NOT_FOUND, () -> service.replaceEmergencyContacts(recipientId, ANA,
                new EmergencyContactsRequest(List.of(luis.getId(), UUID.randomUUID()))));
        assertThat(ana.getEscalationOrder()).isEqualTo(1);
        assertThat(luis.isEmergencyContact()).isFalse();
    }

    @Test
    void replaceEmergencyContacts_conRepetidos_respondeValidationFailed() {
        assertFails(ErrorCode.VALIDATION_FAILED, () -> service.replaceEmergencyContacts(recipientId, ANA,
                new EmergencyContactsRequest(List.of(ana.getId(), ana.getId()))));
    }

    private static void assertFails(ErrorCode expected, ThrowingCallable action) {
        assertThatThrownBy(action).isInstanceOfSatisfying(ApiException.class,
                ex -> assertThat(ex.getErrorCode()).isEqualTo(expected));
    }
}
