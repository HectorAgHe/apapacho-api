package dev.hagsoft.apapachoapi.modules.alerts.business;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

/**
 * Valores de {@code apapacho.alerts} en application.yml.
 *
 * @param escalateAfter cuánto se espera una respuesta antes de mandar SMS al siguiente contacto
 * @param retryAfter    cuánto se espera al terminar una ronda antes de empezar otra
 * @param smsRounds     en cuántas rondas se manda SMS, que tiene costo; las demás son solo push
 */
@ConfigurationProperties("apapacho.alerts")
public record AlertProperties(Duration escalateAfter, Duration retryAfter, int smsRounds) {
}
