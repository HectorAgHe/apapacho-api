package dev.hagsoft.apapachoapi.modules.alerts.business;

import dev.hagsoft.apapachoapi.modules.alerts.data.Alert;
import dev.hagsoft.apapachoapi.modules.alerts.data.AlertDelivery;
import dev.hagsoft.apapachoapi.modules.alerts.data.AlertDeliveryRepository;
import dev.hagsoft.apapachoapi.modules.alerts.data.AlertRepository;
import dev.hagsoft.apapachoapi.modules.alerts.data.DeliveryChannel;
import dev.hagsoft.apapachoapi.modules.alerts.data.DeliveryType;
import dev.hagsoft.apapachoapi.modules.carecircle.business.EmergencyContactService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Decide a quién avisar y cuándo.
 *
 * <p>Los avisos van por rondas, que se repiten hasta que alguien responda. En cada ronda el push sale a todos
 * los contactos de emergencia al inicio, y el SMS va de uno en uno, en el orden que definió la familia.
 * Después de algunas rondas ya no hay SMS, para que el costo tenga un tope, pero el push sigue.</p>
 *
 * <p>Aquí solo se registra a quién avisar. El envío real lo hará el módulo notifications.</p>
 */
@Service
@RequiredArgsConstructor
public class AlertEscalationService {

    private final AlertRepository alertRepository;
    private final AlertDeliveryRepository deliveryRepository;
    private final EmergencyContactService emergencyContacts;
    private final AlertProperties properties;
    private final Clock clock;

    void start(Alert alert, List<UUID> contacts, Instant now) {
        startRound(alert, contacts, now);
    }

    @Transactional(readOnly = true)
    public List<UUID> findPending() {
        return alertRepository.findIdsToEscalate(Instant.now(clock));
    }

    /**
     * Da el siguiente paso. Vuelve a revisar la alerta ya bloqueada, porque alguien pudo responder (u otra
     * instancia de la API pudo avisar) después de que se armó la lista de pendientes.
     */
    @Transactional
    public void escalate(UUID alertId) {
        Instant now = Instant.now(clock).truncatedTo(ChronoUnit.SECONDS);
        alertRepository.findByIdForUpdate(alertId)
                .filter(alert -> alert.getNextEscalationAt() != null && !alert.getNextEscalationAt().isAfter(now))
                .ifPresent(alert -> takeNextStep(alert,
                        emergencyContacts.findAccountIds(alert.getRecipientId()), now));
    }

    /** Avisa por push que fue falsa alarma, solo a quienes ya habían recibido el SOS. */
    void notifyCancellation(Alert alert) {
        deliveryRepository.findNotifiedAccountIds(alert.getId())
                .forEach(accountId -> register(alert, accountId, DeliveryType.CANCELLATION, DeliveryChannel.PUSH));
    }

    private void takeNextStep(Alert alert, List<UUID> contacts, Instant now) {
        List<UUID> waiting = waitingForSms(alert, contacts);
        if (waiting.isEmpty()) {
            startRound(alert, contacts, now);
        } else {
            sendNextSms(alert, waiting, now);
        }
    }

    private void startRound(Alert alert, List<UUID> contacts, Instant now) {
        alert.startNextRound();
        contacts.forEach(accountId -> register(alert, accountId, DeliveryType.SOS, DeliveryChannel.PUSH));
        sendNextSms(alert, waitingForSms(alert, contacts), now);
    }

    /** Manda el SMS a quien sigue, si falta alguien, y programa el siguiente paso. */
    private void sendNextSms(Alert alert, List<UUID> waiting, Instant now) {
        if (!waiting.isEmpty()) {
            register(alert, waiting.getFirst(), DeliveryType.SOS, DeliveryChannel.SMS);
        }
        boolean someoneLeft = waiting.size() > 1;
        alert.scheduleNextNotice(now.plus(someoneLeft ? properties.escalateAfter() : properties.retryAfter()));
    }

    private List<UUID> waitingForSms(Alert alert, List<UUID> contacts) {
        if (alert.getRound() > properties.smsRounds()) {
            return List.of();
        }
        Set<UUID> notified = deliveryRepository.findAccountIdsWithSms(alert.getId(), alert.getRound());
        return contacts.stream().filter(accountId -> !notified.contains(accountId)).toList();
    }

    private void register(Alert alert, UUID accountId, DeliveryType type, DeliveryChannel channel) {
        deliveryRepository.save(new AlertDelivery(
                UUID.randomUUID(), alert.getId(), accountId, type, channel, alert.getRound()));
    }
}
