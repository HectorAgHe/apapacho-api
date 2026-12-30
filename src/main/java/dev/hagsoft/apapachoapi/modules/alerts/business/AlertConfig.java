package dev.hagsoft.apapachoapi.modules.alerts.business;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

/** {@code @EnableScheduling} enciende las tareas programadas ({@code @Scheduled}) de {@link AlertEscalationJob}. */
@Configuration
@EnableScheduling
@EnableConfigurationProperties(AlertProperties.class)
class AlertConfig {
}
