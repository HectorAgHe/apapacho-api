package dev.hagsoft.apapachoapi.shared.error;

import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

import java.util.List;

/**
 * Único punto donde las excepciones se convierten en respuestas HTTP con formato RFC 9457
 * (application/problem+json). Ejemplo de respuesta:
 *
 * <pre>
 * {
 *   "type": "about:blank",
 *   "title": "Conflict",
 *   "status": 409,
 *   "detail": "El id ya pertenece a otro registro.",
 *   "code": "ID_CONFLICT"
 * }
 * </pre>
 *
 * <p>Extiende {@link ResponseEntityExceptionHandler}, que ya sabe convertir los errores propios de
 * Spring MVC (ruta inexistente, JSON mal formado, método no permitido...). Aquí solo le agregamos
 * nuestro "code" y manejamos nuestras excepciones.</p>
 */
@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

    static final String CODE_PROPERTY = "code";

    /** Errores de negocio lanzados por los servicios. */
    @ExceptionHandler(ApiException.class)
    public ResponseEntity<ProblemDetail> handleApiException(ApiException ex) {
        return problem(ex.getErrorCode(), ex.getMessage());
    }

    /** Dos escrituras sobre el mismo registro: la segunda llegó con una rowVersion vieja. */
    @ExceptionHandler(OptimisticLockingFailureException.class)
    public ResponseEntity<ProblemDetail> handleOptimisticLock(OptimisticLockingFailureException ex) {
        return problem(ErrorCode.CONCURRENT_MODIFICATION,
                "El registro fue modificado por otra operación. Vuelve a cargarlo.");
    }

    /**
     * La base rechazó el cambio por una regla UNIQUE o una llave foránea. Los servicios revisan esto antes
     * de guardar, así que solo ocurre si dos peticiones guardan lo mismo a la vez. Reintentar lo resuelve.
     */
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ProblemDetail> handleDataIntegrity(DataIntegrityViolationException ex) {
        log.warn("La base rechazó un cambio por una restricción: {}", ex.getClass().getSimpleName());
        return problem(ErrorCode.CONCURRENT_MODIFICATION,
                "Otra operación guardó lo mismo al mismo tiempo. Intenta de nuevo.");
    }

    /** Cualquier otra cosa: se registra completa en el log del servidor y al cliente solo se le dice que falló. */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ProblemDetail> handleUnexpected(Exception ex) {
        log.error("Error no controlado", ex);
        return problem(ErrorCode.INTERNAL_ERROR, "Ocurrió un error inesperado.");
    }

    /** Falla de @Valid en el cuerpo de la petición: devuelve la lista de campos inválidos. */
    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(MethodArgumentNotValidException ex,
                                                                  HttpHeaders headers,
                                                                  HttpStatusCode status,
                                                                  WebRequest request) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, "La petición tiene campos inválidos.");
        problem.setProperty(CODE_PROPERTY, ErrorCode.VALIDATION_FAILED.name());

        List<FieldViolation> errors = ex.getBindingResult().getFieldErrors().stream()
                .map(error -> new FieldViolation(error.getField(), error.getDefaultMessage()))
                .toList();
        problem.setProperty("errors", errors);

        return handleExceptionInternal(ex, problem, headers, status, request);
    }

    /** Todas las respuestas que arma la clase base pasan por aquí: les agregamos "code" si no lo tienen. */
    @Override
    protected ResponseEntity<Object> handleExceptionInternal(Exception ex,
                                                             Object body,
                                                             HttpHeaders headers,
                                                             HttpStatusCode statusCode,
                                                             WebRequest request) {
        ResponseEntity<Object> response = super.handleExceptionInternal(ex, body, headers, statusCode, request);
        if (response != null && response.getBody() instanceof ProblemDetail problem && !hasCode(problem)) {
            problem.setProperty(CODE_PROPERTY, ErrorCode.fromStatus(statusCode).name());
        }
        return response;
    }

    private static boolean hasCode(ProblemDetail problem) {
        return problem.getProperties() != null && problem.getProperties().containsKey(CODE_PROPERTY);
    }

    private static ResponseEntity<ProblemDetail> problem(ErrorCode code, String detail) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(code.getStatus(), detail);
        problem.setProperty(CODE_PROPERTY, code.name());
        return ResponseEntity.status(code.getStatus()).body(problem);
    }

    /** Un campo inválido dentro de la respuesta de validación. */
    public record FieldViolation(String field, String message) {
    }
}
