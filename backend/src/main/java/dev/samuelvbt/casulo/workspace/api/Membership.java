package dev.samuelvbt.casulo.workspace.api;

import dev.samuelvbt.casulo.workspace.domain.WorkspaceRole;
import java.util.UUID;

/** O vínculo de uma pessoa com um espaço, como outros módulos enxergam. */
public record Membership(UUID workspaceId, UUID userId, WorkspaceRole role) {
}
