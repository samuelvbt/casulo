package dev.samuelvbt.casulo.shared.error;

/** Categoria do erro de negócio. O handler traduz cada uma para um status HTTP. */
public enum ErrorType {
    BAD_REQUEST,
    UNAUTHORIZED,
    FORBIDDEN,
    NOT_FOUND,
    CONFLICT,
    BUSINESS_RULE
}
