package dev.hagsoft.apapachoapi;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

/**
 * Levanta la aplicación completa contra un PostgreSQL de Testcontainers.
 * Si pasa, significa que: el contexto de Spring arranca, Flyway aplicó todas las migraciones
 * y Hibernate validó que las entidades coinciden con las tablas.
 */
@SpringBootTest
@Import(TestcontainersConfiguration.class)
class ApapachoApiApplicationTests {

    @Test
    void contextLoads() {
    }
}
