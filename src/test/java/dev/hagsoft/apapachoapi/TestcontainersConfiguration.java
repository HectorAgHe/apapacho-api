package dev.hagsoft.apapachoapi;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.utility.DockerImageName;

/**
 * Levanta un PostgreSQL real en Docker para las pruebas que lo necesitan.
 *
 * <p>{@code @ServiceConnection} hace que Spring Boot tome la URL, el usuario y la contraseña del
 * contenedor en lugar de los de application-dev.yml. Requiere Docker Desktop corriendo.</p>
 *
 * <p>Uso: {@code @Import(TestcontainersConfiguration.class)} en la clase de prueba.</p>
 */
@TestConfiguration(proxyBeanMethods = false)
public class TestcontainersConfiguration {

    /** Debe coincidir con la versión mayor de PostgreSQL que se use en producción. */
    private static final String POSTGRES_IMAGE = "postgres:17-alpine";

    @Bean
    @ServiceConnection
    PostgreSQLContainer postgresContainer() {
        return new PostgreSQLContainer(DockerImageName.parse(POSTGRES_IMAGE));
    }
}
