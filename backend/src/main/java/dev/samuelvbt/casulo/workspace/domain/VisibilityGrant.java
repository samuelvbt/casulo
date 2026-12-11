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
 * Compartilhamento de dados individuais com duas chaves: o dono da família pede, e o
 * dono dos dados aceita um termo. Só depois disso o {@code viewer} enxerga os gastos e a
 * renda individuais do {@code dataOwner}. O dono dos dados pode revogar a qualquer momento.
 */
@Entity
@Table(schema = "workspace", name = "visibility_grants")
public class VisibilityGrant extends BaseEntity {

    @Column(name = "workspace_id", nullable = false)
    private UUID workspaceId;

    @Column(name = "data_owner_user_id", nullable = false)
    private UUID dataOwnerUserId;

    @Column(name = "viewer_user_id", nullable = false)
    private UUID viewerUserId;

    @Column(name = "requested_by_user_id", nullable = false)
    private UUID requestedByUserId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private VisibilityGrantStatus status;

    @Column(name = "terms_version", length = 20)
    private String termsVersion;

    @Column(name = "consented_at")
    private Instant consentedAt;

    @Column(name = "revoked_at")
    private Instant revokedAt;

    @Column(name = "responded_at")
    private Instant respondedAt;

    protected VisibilityGrant() {
    }

    public VisibilityGrant(UUID workspaceId, UUID dataOwnerUserId, UUID viewerUserId, UUID requestedByUserId) {
        if (dataOwnerUserId.equals(viewerUserId)) {
            throw DomainException.businessRule("SAME_PERSON", "Escolha duas pessoas diferentes.");
        }
        this.workspaceId = workspaceId;
        this.dataOwnerUserId = dataOwnerUserId;
        this.viewerUserId = viewerUserId;
        this.requestedByUserId = requestedByUserId;
        this.status = VisibilityGrantStatus.PENDING_CONSENT;
    }

    public void consent(String acceptedTermsVersion, Instant now) {
        ensureStatus(VisibilityGrantStatus.PENDING_CONSENT);
        status = VisibilityGrantStatus.ACTIVE;
        termsVersion = acceptedTermsVersion;
        consentedAt = now;
        respondedAt = now;
    }

    public void decline(Instant now) {
        ensureStatus(VisibilityGrantStatus.PENDING_CONSENT);
        status = VisibilityGrantStatus.DECLINED;
        respondedAt = now;
    }

    public void revoke(Instant now) {
        if (!isOpen()) {
            throw DomainException.businessRule("GRANT_CLOSED", "Este compartilhamento já foi encerrado.");
        }
        status = VisibilityGrantStatus.REVOKED;
        revokedAt = now;
    }

    public boolean isOpen() {
        return status == VisibilityGrantStatus.PENDING_CONSENT || status == VisibilityGrantStatus.ACTIVE;
    }

    public boolean involves(UUID userId) {
        return dataOwnerUserId.equals(userId) || viewerUserId.equals(userId);
    }

    private void ensureStatus(VisibilityGrantStatus expected) {
        if (status != expected) {
            throw DomainException.businessRule("GRANT_NOT_PENDING", "Este pedido já foi respondido.");
        }
    }

    public UUID getWorkspaceId() {
        return workspaceId;
    }

    public UUID getDataOwnerUserId() {
        return dataOwnerUserId;
    }

    public UUID getViewerUserId() {
        return viewerUserId;
    }

    public VisibilityGrantStatus getStatus() {
        return status;
    }

    public String getTermsVersion() {
        return termsVersion;
    }

    public Instant getConsentedAt() {
        return consentedAt;
    }

    public Instant getRevokedAt() {
        return revokedAt;
    }
}
