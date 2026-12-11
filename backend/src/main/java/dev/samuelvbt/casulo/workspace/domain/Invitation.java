package dev.samuelvbt.casulo.workspace.domain;

import dev.samuelvbt.casulo.shared.domain.BaseEntity;
import dev.samuelvbt.casulo.shared.error.DomainException;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

/**
 * Convite para entrar numa família. Pode ser dirigido a uma pessoa (pelo código público)
 * ou ser um link de uso único, que qualquer pessoa logada com o link pode aceitar.
 */
@Entity
@Table(schema = "workspace", name = "invitations")
public class Invitation extends BaseEntity {

    @Column(name = "workspace_id", nullable = false)
    private UUID workspaceId;

    @Column(name = "invited_by_user_id", nullable = false)
    private UUID invitedByUserId;

    @Column(name = "invitee_user_id")
    private UUID inviteeUserId;

    @Column(name = "token_hash", length = 64)
    private String tokenHash;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private WorkspaceRole role;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private InvitationStatus status;

    @Column(name = "expires_at", nullable = false)
    private Instant expiresAt;

    @Column(name = "responded_at")
    private Instant respondedAt;

    protected Invitation() {
    }

    private Invitation(UUID workspaceId, UUID invitedByUserId, UUID inviteeUserId, String tokenHash,
                       WorkspaceRole role, Instant expiresAt) {
        this.workspaceId = workspaceId;
        this.invitedByUserId = invitedByUserId;
        this.inviteeUserId = inviteeUserId;
        this.tokenHash = tokenHash;
        this.role = role;
        this.status = InvitationStatus.PENDING;
        this.expiresAt = expiresAt;
    }

    public static Invitation forPerson(UUID workspaceId, UUID invitedBy, UUID invitee, WorkspaceRole role, Instant expiresAt) {
        return new Invitation(workspaceId, invitedBy, invitee, null, role, expiresAt);
    }

    public static Invitation byLink(UUID workspaceId, UUID invitedBy, String tokenHash, WorkspaceRole role, Instant expiresAt) {
        return new Invitation(workspaceId, invitedBy, null, tokenHash, role, expiresAt);
    }

    public boolean isOpen(Instant now) {
        return status == InvitationStatus.PENDING && now.isBefore(expiresAt);
    }

    public boolean isAddressedTo(UUID userId) {
        return userId.equals(inviteeUserId);
    }

    public void accept(UUID userId, Instant now) {
        ensureOpen(now);
        inviteeUserId = userId;
        status = InvitationStatus.ACCEPTED;
        respondedAt = now;
    }

    public void reject(Instant now) {
        ensureOpen(now);
        status = InvitationStatus.REJECTED;
        respondedAt = now;
    }

    public void revoke(Instant now) {
        ensureOpen(now);
        status = InvitationStatus.REVOKED;
        respondedAt = now;
    }

    private void ensureOpen(Instant now) {
        if (!isOpen(now)) {
            throw DomainException.businessRule("INVITATION_CLOSED", "Este convite expirou ou já foi respondido.");
        }
    }

    public UUID getWorkspaceId() {
        return workspaceId;
    }

    public UUID getInvitedByUserId() {
        return invitedByUserId;
    }

    public UUID getInviteeUserId() {
        return inviteeUserId;
    }

    public WorkspaceRole getRole() {
        return role;
    }

    public InvitationStatus getStatus() {
        return status;
    }

    public Instant getExpiresAt() {
        return expiresAt;
    }
}
