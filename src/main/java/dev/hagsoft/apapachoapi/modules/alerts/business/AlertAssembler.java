package dev.hagsoft.apapachoapi.modules.alerts.business;

import dev.hagsoft.apapachoapi.modules.alerts.business.dto.AlertResponse;
import dev.hagsoft.apapachoapi.modules.alerts.data.Alert;
import dev.hagsoft.apapachoapi.modules.alerts.data.AlertAck;
import dev.hagsoft.apapachoapi.modules.alerts.data.AlertAckRepository;
import dev.hagsoft.apapachoapi.modules.alerts.data.AlertDelivery;
import dev.hagsoft.apapachoapi.modules.alerts.data.AlertDeliveryRepository;
import dev.hagsoft.apapachoapi.modules.identity.business.AccountService;
import dev.hagsoft.apapachoapi.modules.identity.business.dto.AccountSummary;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Arma la respuesta de una alerta con sus avisos, sus "yo atiendo" y los nombres de las personas.
 * No es un mapper estático como en otros módulos porque necesita consultar varias tablas; trae todo de una
 * vez para que una página de 20 alertas no haga 20 consultas.
 */
@Component
@RequiredArgsConstructor
class AlertAssembler {

    private final AlertDeliveryRepository deliveryRepository;
    private final AlertAckRepository ackRepository;
    private final AccountService accountService;

    AlertResponse toResponse(Alert alert) {
        return toResponses(List.of(alert)).getFirst();
    }

    Page<AlertResponse> toResponses(Page<Alert> page) {
        return new PageImpl<>(toResponses(page.getContent()), page.getPageable(), page.getTotalElements());
    }

    private List<AlertResponse> toResponses(List<Alert> alerts) {
        List<UUID> ids = alerts.stream().map(Alert::getId).toList();
        List<AlertDelivery> deliveries = deliveryRepository.findLatest(ids);
        List<AlertAck> acks = ackRepository.findByAlertIdInOrderByAckAt(ids);

        Map<UUID, AccountSummary> accounts = accountService.findSummaries(Stream.of(
                        deliveries.stream().map(AlertDelivery::getAccountId),
                        acks.stream().map(AlertAck::getAccountId),
                        alerts.stream().map(Alert::getResolvedBy).filter(Objects::nonNull))
                .flatMap(stream -> stream).collect(Collectors.toSet()));
        Map<UUID, List<AlertDelivery>> deliveriesByAlert =
                deliveries.stream().collect(Collectors.groupingBy(AlertDelivery::getAlertId));
        Map<UUID, List<AlertAck>> acksByAlert = acks.stream().collect(Collectors.groupingBy(AlertAck::getAlertId));

        return alerts.stream()
                .map(alert -> toResponse(alert, deliveriesByAlert.getOrDefault(alert.getId(), List.of()),
                        acksByAlert.getOrDefault(alert.getId(), List.of()), accounts))
                .toList();
    }

    private static AlertResponse toResponse(Alert alert, List<AlertDelivery> deliveries, List<AlertAck> acks,
                                            Map<UUID, AccountSummary> accounts) {
        return new AlertResponse(
                alert.getId(),
                alert.getSource(),
                alert.getStatus(),
                alert.getCreatedOnDeviceAt(),
                alert.getReceivedAt(),
                alert.getRound(),
                alert.getNextEscalationAt(),
                deliveries.stream().map(delivery -> new AlertResponse.Delivery(
                        delivery.getAccountId(), accounts.get(delivery.getAccountId()).name(),
                        delivery.getType(), delivery.getChannel(), delivery.getRound(), delivery.getStatus(),
                        delivery.getSentAt())).toList(),
                acks.stream().map(ack -> new AlertResponse.Acknowledgement(
                        ack.getAccountId(), accounts.get(ack.getAccountId()).name(), ack.getAckAt())).toList(),
                alert.getResolvedBy() != null ? new AlertResponse.Resolution(
                        alert.getResolvedBy(), accounts.get(alert.getResolvedBy()).name(), alert.getResolvedAt())
                        : null,
                alert.getCancelledAt());
    }
}
