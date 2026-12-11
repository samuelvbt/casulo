package dev.samuelvbt.casulo.workspace.domain;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface InvitationRepository extends JpaRepository<Invitation, UUID> {

    Optional<Invitation> findByTokenHash(String tokenHash);

    List<Invitation> findByInviteeUserIdAndStatus(UUID inviteeUserId, InvitationStatus status);

    boolean existsByWorkspaceIdAndInviteeUserIdAndStatus(UUID workspaceId, UUID inviteeUserId, InvitationStatus status);
}
