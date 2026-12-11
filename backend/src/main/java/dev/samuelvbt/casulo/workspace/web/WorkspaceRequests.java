package dev.samuelvbt.casulo.workspace.web;

import dev.samuelvbt.casulo.workspace.domain.WorkspaceRole;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.UUID;

public final class WorkspaceRequests {

    private WorkspaceRequests() {
    }

    public record CreateFamilyRequest(@NotBlank @Size(min = 2, max = 80) String name) {
    }

    public record ChangeRoleRequest(@NotNull WorkspaceRole role) {
    }

    /** Sem {@code inviteeCode}, o convite vira um link de uso único. */
    public record CreateInvitationRequest(@NotNull WorkspaceRole role, @Size(max = 7) String inviteeCode) {
    }

    public record AcceptLinkRequest(@NotBlank String token) {
    }

    public record RequestVisibilityRequest(@NotNull UUID dataOwnerUserId, @NotNull UUID viewerUserId) {
    }

    public record ConsentRequest(@NotBlank String termsVersion) {
    }
}
