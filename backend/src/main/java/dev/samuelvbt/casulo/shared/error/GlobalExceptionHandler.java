package dev.samuelvbt.casulo.shared.error;

import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

/**
 * Converte exceções em respostas no formato Problem Details (RFC 9457).
 * Todo erro sai com {@code status}, {@code title}, {@code detail} e um {@code code} estável.
 */
@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

    private static final Logger LOG = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    private static final Map<ErrorType, HttpStatus> STATUS_BY_TYPE = Map.of(
            ErrorType.BAD_REQUEST, HttpStatus.BAD_REQUEST,
            ErrorType.UNAUTHORIZED, HttpStatus.UNAUTHORIZED,
            ErrorType.FORBIDDEN, HttpStatus.FORBIDDEN,
            ErrorType.NOT_FOUND, HttpStatus.NOT_FOUND,
            ErrorType.CONFLICT, HttpStatus.CONFLICT,
            ErrorType.BUSINESS_RULE, HttpStatus.UNPROCESSABLE_ENTITY);

    @ExceptionHandler(DomainException.class)
    public ProblemDetail handleDomainException(DomainException exception) {
        HttpStatus status = STATUS_BY_TYPE.get(exception.getType());
        return problem(status, exception.getCode(), exception.getMessage());
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ProblemDetail handleDataIntegrityViolation(DataIntegrityViolationException exception) {
        LOG.warn("Violação de integridade no banco: {}", exception.getMostSpecificCause().getMessage());
        return problem(HttpStatus.CONFLICT, "DATA_CONFLICT", "A operação conflita com dados já existentes.");
    }

    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(
            MethodArgumentNotValidException exception, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        ProblemDetail body = problem(HttpStatus.BAD_REQUEST, "VALIDATION_FAILED", "Alguns campos estão inválidos.");
        body.setProperty("errors", fieldErrorsOf(exception));
        return ResponseEntity.badRequest().body(body);
    }

    private static List<Map<String, String>> fieldErrorsOf(MethodArgumentNotValidException exception) {
        return exception.getBindingResult().getFieldErrors().stream()
                .map(GlobalExceptionHandler::toFieldError)
                .toList();
    }

    private static Map<String, String> toFieldError(FieldError error) {
        String message = error.getDefaultMessage() == null ? "inválido" : error.getDefaultMessage();
        return Map.of("field", error.getField(), "message", message);
    }

    private static ProblemDetail problem(HttpStatus status, String code, String detail) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, detail);
        problem.setTitle(status.getReasonPhrase());
        problem.setProperty("code", code);
        return problem;
    }
}
