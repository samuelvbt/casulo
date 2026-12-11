package dev.samuelvbt.casulo.identity.api;

/** Nome e e-mail, usados só pelo módulo de notificações para enviar mensagens. */
public record UserContact(String name, String email) {
}
