package dev.samuelvbt.casulo.workspace.domain;

import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface VisibilityGrantRepository extends JpaRepository<VisibilityGrant, UUID> {

    List<VisibilityGrant> findByWorkspaceId(UUID workspaceId);

    List<VisibilityGrant> findByDataOwnerUserIdAndStatus(UUID dataOwnerUserId, VisibilityGrantStatus status);

    boolean existsByWorkspaceIdAndDataOwnerUserIdAndViewerUserIdAndStatusIn(
            UUID workspaceId, UUID dataOwnerUserId, UUID viewerUserId, Collection<VisibilityGrantStatus> statuses);
}
