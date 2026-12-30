package dev.hagsoft.apapachoapi.modules.alerts.business;

import dev.hagsoft.apapachoapi.modules.alerts.business.dto.AlertResponse;
import dev.hagsoft.apapachoapi.modules.alerts.business.dto.RaiseAlertRequest;
import dev.hagsoft.apapachoapi.modules.alerts.data.Alert;
import dev.hagsoft.apapachoapi.modules.alerts.data.AlertAck;
import dev.hagsoft.apapachoapi.modules.alerts.data.AlertAckRepository;
import dev.hagsoft.apapachoapi.modules.alerts.data.AlertRepository;
import dev.hagsoft.apapachoapi.modules.carecircle.business.CareAccessService;
import dev.hagsoft.apapachoapi.modules.carecircle.business.EmergencyContactService;
import dev.hagsoft.apapachoapi.shared.error.ApiException;
import dev.hagsoft.apapachoapi.shared.error.ErrorCode;
import dev.hagsoft.apapachoapi.shared.web.PageResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** El SOS: la tablet lo envía o lo apaga; la familia lo consulta, dice "yo atiendo" y lo cierra. */
@Service
@RequiredArgsConstructor
public class AlertService {

    static final int MAX_PAGE_SIZE = 100;

    private final AlertRepository alertRepository;
    private final AlertAckRepository ackRepository;
    private final AlertEscalationService escalation;
    private final AlertAssembler assembler;
    private final EmergencyContactService emergencyContacts;
    private final CareAccessService access;
    private final Clock clock;

    /**
     * Idempotente: la tablet reintenta con el mismo id hasta recibir respuesta, y aquí solo se crea una
     * alerta. El bloqueo del círculo forma en fila los reintentos simultáneos: el segundo espera, encuentra
     * la alerta ya guardada y la devuelve, en lugar de fallar.
     */
    @Transactional
    public AlertResponse raise(UUID recipientId, RaiseAlertRequest request) {
        List<UUID> contacts = emergencyContacts.findAccountIdsForUpdate(recipientId);

        Optional<Alert> existing = alertRepository.findById(request.id());
        if (existing.isPresent()) {
            return assembler.toResponse(requireSameOwner(existing.get(), recipientId));
        }

        Instant now = now();
        Alert alert = alertRepository.save(new Alert(request.id(), recipientId, request.source(),
                createdOnDeviceAt(request.createdOnDeviceAt(), now), now));
        escalation.start(alert, contacts, now);
        return assembler.toResponse(alert);
    }

    /** Para la tablet, que anuncia en voz a quién se avisó y quién atiende. */
    @Transactional(readOnly = true)
    public AlertResponse findForDevice(UUID recipientId, UUID alertId) {
        return assembler.toResponse(requireAlert(alertRepository.findByIdAndRecipientId(alertId, recipientId)));
    }

    /**
     * El adulto mayor la apaga: se activó por error o ya está bien. Se puede aunque alguien ya haya dicho
     * "yo atiendo". Repetirlo no cambia nada ni vuelve a avisar.
     */
    @Transactional
    public AlertResponse cancel(UUID recipientId, UUID alertId) {
        Alert alert = lock(recipientId, alertId);
        if (!alert.isClosed()) {
            alert.cancel(now());
            escalation.notifyCancellation(alert);
        }
        return assembler.toResponse(alert);
    }

    @Transactional(readOnly = true)
    public AlertResponse findOne(UUID recipientId, UUID alertId, UUID accountId) {
        access.requireMember(recipientId, accountId);
        return findForDevice(recipientId, alertId);
    }

    /** Historial, de la más reciente a la más antigua. El orden es fijo: se ignora el que pida el cliente. */
    @Transactional(readOnly = true)
    public PageResponse<AlertResponse> findAll(UUID recipientId, UUID accountId, Pageable pageable) {
        access.requireMember(recipientId, accountId);
        Pageable page = PageRequest.of(pageable.getPageNumber(), Math.min(pageable.getPageSize(), MAX_PAGE_SIZE),
                Sort.by(Sort.Direction.DESC, "receivedAt", "id"));
        return PageResponse.from(assembler.toResponses(alertRepository.findByRecipientId(recipientId, page)));
    }

    /**
     * "Yo atiendo". Repetirlo no cambia nada. Si alguien más ya respondió, también se registra: en una
     * emergencia es mejor saber de los dos que rechazar al segundo.
     */
    @Transactional
    public AlertResponse acknowledge(UUID recipientId, UUID alertId, UUID accountId) {
        Alert alert = lockForMember(recipientId, alertId, accountId);
        if (!ackRepository.existsByAlertIdAndAccountId(alertId, accountId)) {
            if (alert.isClosed()) {
                throw new ApiException(ErrorCode.ALERT_ALREADY_CLOSED, "Esta alerta ya se cerró o se canceló.");
            }
            alert.acknowledge();
            ackRepository.save(new AlertAck(UUID.randomUUID(), alertId, accountId, now()));
        }
        return assembler.toResponse(alert);
    }

    /** Cierra la alerta. Si ya estaba cerrada o cancelada, la deja como está. */
    @Transactional
    public AlertResponse resolve(UUID recipientId, UUID alertId, UUID accountId) {
        Alert alert = lockForMember(recipientId, alertId, accountId);
        if (!alert.isClosed()) {
            alert.resolve(accountId, now());
        }
        return assembler.toResponse(alert);
    }

    private Alert lockForMember(UUID recipientId, UUID alertId, UUID accountId) {
        access.requireMember(recipientId, accountId);
        return lock(recipientId, alertId);
    }

    private Alert lock(UUID recipientId, UUID alertId) {
        return requireAlert(alertRepository.findByIdForUpdate(alertId)
                .filter(alert -> alert.getRecipientId().equals(recipientId)));
    }

    /** Si el reloj de la tablet está adelantado, no guardamos una fecha futura. */
    private static Instant createdOnDeviceAt(Instant reported, Instant now) {
        return reported == null || reported.isAfter(now) ? now : reported.truncatedTo(ChronoUnit.SECONDS);
    }

    private Instant now() {
        return Instant.now(clock).truncatedTo(ChronoUnit.SECONDS);
    }

    private static Alert requireAlert(Optional<Alert> alert) {
        return alert.orElseThrow(() -> new ApiException(ErrorCode.ALERT_NOT_FOUND, "No encontramos esa alerta."));
    }

    private static Alert requireSameOwner(Alert alert, UUID recipientId) {
        if (!alert.getRecipientId().equals(recipientId)) {
            throw new ApiException(ErrorCode.ID_CONFLICT, "Ese id ya se usó. Genera uno nuevo.");
        }
        return alert;
    }
}
