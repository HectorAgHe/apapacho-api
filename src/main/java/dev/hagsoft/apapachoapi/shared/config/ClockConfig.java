package dev.hagsoft.apapachoapi.shared.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;

/**
 * Reloj de la aplicación.
 *
 * <p>Los servicios reciben este {@link Clock} por constructor y usan {@code Instant.now(clock)}
 * en lugar de {@code Instant.now()}. En pruebas se pasa un reloj fijo
 * ({@code Clock.fixed(...)}) para comprobar, por ejemplo, que un código de vinculación vence.</p>
 */
@Configuration
public class ClockConfig {

    @Bean
    public Clock clock() {
        return Clock.systemUTC();
    }
}
