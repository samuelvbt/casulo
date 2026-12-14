package dev.samuelvbt.casulo.finance.domain;

import dev.samuelvbt.casulo.shared.domain.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

/**
 * Forma de pagamento de um espaço. Compartilhada (sem dono) ou individual (de um membro).
 *
 * <p>Espaço e dono são só UUIDs: o módulo finance não conhece workspace nem identity.
 * Tipo, escopo e dono nunca mudam. Formas não são apagadas, só arquivadas.
 */
@Entity
@Table(schema = "finance", name = "payment_methods")
public class PaymentMethod extends BaseEntity {

    @Column(name = "workspace_id", nullable = false, updatable = false)
    private UUID workspaceId;

    @Column(name = "owner_user_id", updatable = false)
    private UUID ownerUserId;

    @Column(nullable = false, length = 60)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20, updatable = false)
    private PaymentMethodType type;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20, updatable = false)
    private PaymentMethodScope scope;

    @Column(name = "archived_at")
    private Instant archivedAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected PaymentMethod() {
    }

    private PaymentMethod(UUID workspaceId, String name, PaymentMethodType type, PaymentMethodScope scope,
                          UUID ownerUserId) {
        this.workspaceId = workspaceId;
        this.type = type;
        this.scope = scope;
        this.ownerUserId = ownerUserId;
        rename(name);
    }

    public static PaymentMethod shared(UUID workspaceId, String name, PaymentMethodType type) {
        return new PaymentMethod(workspaceId, name, type, PaymentMethodScope.SHARED, null);
    }

    public static PaymentMethod individual(UUID workspaceId, String name, PaymentMethodType type, UUID ownerUserId) {
        return new PaymentMethod(workspaceId, name, type, PaymentMethodScope.INDIVIDUAL, ownerUserId);
    }

    public void rename(String newName) {
        this.name = newName.strip();
    }

    public void archive(Instant when) {
        if (archivedAt == null) {
            archivedAt = when;
        }
    }

    public boolean isArchived() {
        return archivedAt != null;
    }

    public boolean isOwnedBy(UUID userId) {
        return ownerUserId != null && ownerUserId.equals(userId);
    }

    @PrePersist
    @PreUpdate
    void touchUpdatedAt() {
        updatedAt = Instant.now();
    }

    public UUID getWorkspaceId() {
        return workspaceId;
    }

    public UUID getOwnerUserId() {
        return ownerUserId;
    }

    public String getName() {
        return name;
    }

    public PaymentMethodType getType() {
        return type;
    }

    public PaymentMethodScope getScope() {
        return scope;
    }

    public Instant getArchivedAt() {
        return archivedAt;
    }
}
