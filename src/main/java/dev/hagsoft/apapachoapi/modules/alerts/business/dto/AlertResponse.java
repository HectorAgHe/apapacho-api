package dev.hagsoft.apapachoapi.modules.alerts.business.dto;

import dev.hagsoft.apapachoapi.modules.alerts.data.AlertSource;
import dev.hagsoft.apapachoapi.modules.alerts.data.AlertStatus;
import dev.hagsoft.apapachoapi.modules.alerts.data.DeliveryChannel;
import dev.hagsoft.apapachoapi.modules.alerts.data.DeliveryStatus;
import dev.hagsoft.apapachoapi.modules.alerts.data.DeliveryType;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * @param round            ronda de avisos en curso
 * @param nextEscalationAt cuándo toca el siguiente aviso si nadie responde; null si ya no se avisa
 * @param deliveries       el último aviso de cada persona por cada medio
 * @param acknowledgements quién dijo "yo atiendo", el primero al principio
 * @param resolution       qué familiar la cerró; null si nadie
 * @param cancelledAt      cuándo la apagó el adulto mayor; null si no lo hizo
 */
public record AlertResponse(
        UUID id,
        AlertSource source,
        AlertStatus status,
        Instant createdOnDeviceAt,
        Instant receivedAt,
        int round,
        Instant nextEscalationAt,
        List<Delivery> deliveries,
        List<Acknowledgement> acknowledgements,
        Resolution resolution,
        Instant cancelledAt
) {

    public record Delivery(UUID accountId, String name, DeliveryType type, DeliveryChannel channel, int round,
                           DeliveryStatus status, Instant sentAt) {
    }

    public record Acknowledgement(UUID accountId, String name, Instant at) {
    }

    public record Resolution(UUID accountId, String name, Instant at) {
    }
}
