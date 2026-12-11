package dev.samuelvbt.casulo.identity.api;

import java.util.UUID;

/** O mínimo que outros módulos podem saber de uma pessoa. Sem e-mail, sem senha. */
public record UserSummary(UUID id, String name, String publicCode) {
}
