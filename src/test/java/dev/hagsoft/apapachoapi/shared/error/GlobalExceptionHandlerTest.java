package dev.hagsoft.apapachoapi.shared.error;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.orm.ObjectOptimisticLockingFailureException;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Prueba unitaria: se crea el objeto con "new" y se llaman sus métodos. No arranca Spring,
 * por eso es muy rápida.
 */
class GlobalExceptionHandlerTest {

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

    @Test
    void handleApiException_conIdConflict_devuelve409ConCodigoYMensaje() {
        ResponseEntity<ProblemDetail> response =
                handler.handleApiException(new ApiException(ErrorCode.ID_CONFLICT, "El id ya existe."));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().getDetail()).isEqualTo("El id ya existe.");
        assertThat(response.getBody().getProperties()).containsEntry("code", "ID_CONFLICT");
    }

    @Test
    void handleOptimisticLock_conVersionVieja_devuelve409ConcurrentModification() {
        ResponseEntity<ProblemDetail> response = handler.handleOptimisticLock(
                new ObjectOptimisticLockingFailureException(Object.class, "id"));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(response.getBody().getProperties()).containsEntry("code", "CONCURRENT_MODIFICATION");
    }

    @Test
    void handleUnexpected_conErrorInterno_noExponeElMensajeOriginal() {
        ResponseEntity<ProblemDetail> response =
                handler.handleUnexpected(new IllegalStateException("detalle interno secreto"));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
        assertThat(response.getBody().getDetail()).doesNotContain("secreto");
        assertThat(response.getBody().getProperties()).containsEntry("code", "INTERNAL_ERROR");
    }

    @Test
    void fromStatus_conStatusDeSpring_devuelveCodigoGenerico() {
        assertThat(ErrorCode.fromStatus(HttpStatus.NOT_FOUND)).isEqualTo(ErrorCode.NOT_FOUND);
        assertThat(ErrorCode.fromStatus(HttpStatus.UNSUPPORTED_MEDIA_TYPE)).isEqualTo(ErrorCode.BAD_REQUEST);
        assertThat(ErrorCode.fromStatus(HttpStatus.SERVICE_UNAVAILABLE)).isEqualTo(ErrorCode.INTERNAL_ERROR);
    }
}
