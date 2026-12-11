package dev.samuelvbt.casulo.workspace.api;

import java.util.UUID;

/**
 * Publicado na mesma transação em que um espaço (pessoal ou família) nasce.
 * Quem escuta com {@code @EventListener} e falha desfaz a criação do espaço.
 */
public record WorkspaceCreated(UUID workspaceId) {
}
