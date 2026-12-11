package dev.samuelvbt.casulo.workspace.application;

import dev.samuelvbt.casulo.workspace.domain.VisibilityGrantStatus;
import java.time.Instant;
import java.util.UUID;

/** Um pedido de compartilhamento: quem mostra os dados, para quem, e em que pé está. */
public record GrantView(
        UUID id,
        UUID workspaceId,
        String workspaceName,
        UUID dataOwnerUserId,
        String dataOwnerName,
        UUID viewerUserId,
        String viewerName,
        VisibilityGrantStatus status,
        String termsVersion,
        Instant consentedAt,
        Instant revokedAt) {
}
