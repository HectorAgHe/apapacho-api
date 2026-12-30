package dev.hagsoft.apapachoapi.modules.alerts.business;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.UUID;

/**
 * Tarea programada: cada cierto tiempo busca alertas sin respuesta y vuelve a avisar. La hora del siguiente aviso está en
 * la base y no en memoria, así que un reinicio de la API no hace que se olvide una alerta.
 */
@Slf4j
@Component
@RequiredArgsConstructor
class AlertEscalationJob {

    private final AlertEscalationService escalation;

    @Scheduled(fixedDelayString = "${apapacho.alerts.check-every}",
            initialDelayString = "${apapacho.alerts.check-every}")
    void run() {
        escalation.findPending().forEach(this::escalate);
    }

    /** Si una alerta falla, las demás deben escalar de todos modos. */
    private void escalate(UUID alertId) {
        try {
            escalation.escalate(alertId);
            log.info("Alerta {} sin respuesta: se registró el siguiente aviso", alertId);
        } catch (RuntimeException ex) {
            log.error("No se pudo escalar la alerta {}", alertId, ex);
        }
    }
}
