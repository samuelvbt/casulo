package dev.samuelvbt.casulo.identity.api;

import java.util.UUID;

/** Pede o envio do link de verificação. O token bruto só existe aqui e no e-mail. */
public record EmailVerificationRequested(UUID userId, String name, String email, String rawToken) {
}
