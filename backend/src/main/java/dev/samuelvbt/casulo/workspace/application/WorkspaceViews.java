package dev.samuelvbt.casulo.workspace.application;

import dev.samuelvbt.casulo.workspace.domain.WorkspaceRole;
import dev.samuelvbt.casulo.workspace.domain.WorkspaceType;
import java.util.List;
import java.util.UUID;

/** Respostas de leitura do módulo workspace. São records: nunca expõem as entidades JPA. */
public final class WorkspaceViews {

    private WorkspaceViews() {
    }

    public record WorkspaceSummary(UUID id, String name, WorkspaceType type, WorkspaceRole myRole) {
    }

    public record MemberView(UUID userId, String name, String publicCode, WorkspaceRole role) {
    }

    public record WorkspaceDetails(UUID id, String name, WorkspaceType type, WorkspaceRole myRole, List<MemberView> members) {
    }
}
