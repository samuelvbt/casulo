package dev.samuelvbt.casulo.workspace.domain;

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

@Entity
@Table(schema = "workspace", name = "workspaces")
public class Workspace extends BaseEntity {

    static final String PERSONAL_NAME = "Pessoal";

    @Column(nullable = false, length = 80)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private WorkspaceType type;

    @Column(name = "owner_user_id", nullable = false)
    private UUID ownerUserId;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected Workspace() {
    }

    private Workspace(String name, WorkspaceType type, UUID ownerUserId) {
        this.name = name.strip();
        this.type = type;
        this.ownerUserId = ownerUserId;
    }

    public static Workspace personalOf(UUID userId) {
        return new Workspace(PERSONAL_NAME, WorkspaceType.PERSONAL, userId);
    }

    public static Workspace family(String name, UUID ownerUserId) {
        return new Workspace(name, WorkspaceType.FAMILY, ownerUserId);
    }

    public boolean isPersonal() {
        return type == WorkspaceType.PERSONAL;
    }

    @PrePersist
    @PreUpdate
    void touchUpdatedAt() {
        updatedAt = Instant.now();
    }

    public String getName() {
        return name;
    }

    public WorkspaceType getType() {
        return type;
    }

    public UUID getOwnerUserId() {
        return ownerUserId;
    }
}
