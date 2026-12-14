package dev.samuelvbt.casulo.workspace.api;

import java.util.UUID;

/**
 * Publicado na mesma transação em que alguém sai ou é removido de um espaço, antes de o vínculo ser apagado.
 * Quem escuta com {@code @EventListener} e falha desfaz a saída.
 */
public record MembershipEnded(UUID workspaceId, UUID userId) {
}
