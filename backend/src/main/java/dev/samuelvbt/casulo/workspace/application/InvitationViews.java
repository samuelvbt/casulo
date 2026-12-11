package dev.samuelvbt.casulo.workspace.application;

import dev.samuelvbt.casulo.workspace.domain.WorkspaceRole;
import java.time.Instant;
import java.util.UUID;

public final class InvitationViews {

    private InvitationViews() {
    }

    /** Convite recém-criado. {@code linkToken} e {@code linkUrl} só aparecem nesta resposta, uma única vez. */
    public record CreatedInvitation(UUID id, WorkspaceRole role, Instant expiresAt, String inviteeName,
                                    String linkToken, String linkUrl) {
    }

    public record PendingInvitation(UUID id, UUID workspaceId, String workspaceName, String invitedByName,
                                    WorkspaceRole role, Instant expiresAt) {
    }
}
