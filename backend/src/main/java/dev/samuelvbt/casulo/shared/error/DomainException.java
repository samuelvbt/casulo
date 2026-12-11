package dev.samuelvbt.casulo.shared.error;

/**
 * Erro esperado de negócio. Carrega um código estável ({@code code}) que o app usa
 * para decidir o que mostrar, e uma mensagem legível em português.
 */
public class DomainException extends RuntimeException {

    private final ErrorType type;
    private final String code;

    public DomainException(ErrorType type, String code, String message) {
        super(message);
        this.type = type;
        this.code = code;
    }

    public static DomainException notFound(String code, String message) {
        return new DomainException(ErrorType.NOT_FOUND, code, message);
    }

    public static DomainException conflict(String code, String message) {
        return new DomainException(ErrorType.CONFLICT, code, message);
    }

    public static DomainException forbidden(String code, String message) {
        return new DomainException(ErrorType.FORBIDDEN, code, message);
    }

    public static DomainException businessRule(String code, String message) {
        return new DomainException(ErrorType.BUSINESS_RULE, code, message);
    }

    public static DomainException badRequest(String code, String message) {
        return new DomainException(ErrorType.BAD_REQUEST, code, message);
    }

    public static DomainException unauthorized(String code, String message) {
        return new DomainException(ErrorType.UNAUTHORIZED, code, message);
    }

    public ErrorType getType() {
        return type;
    }

    public String getCode() {
        return code;
    }
}
