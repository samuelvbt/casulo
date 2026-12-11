package dev.samuelvbt.casulo.identity.api;

import java.util.UUID;

/**
 * Evento publicado quando uma conta nasce. O módulo workspace escuta para criar o
 * espaço pessoal, sem que identity precise conhecer workspace.
 */
public record UserRegistered(UUID userId, String name) {
}
