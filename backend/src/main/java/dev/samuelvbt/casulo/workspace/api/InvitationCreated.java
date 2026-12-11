package dev.samuelvbt.casulo.workspace.api;

import java.util.UUID;

/** Publicado quando alguém é convidado pelo código público, para avisar por e-mail. */
public record InvitationCreated(UUID invitationId, UUID inviteeUserId, String workspaceName, String invitedByName) {
}
