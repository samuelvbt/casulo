package dev.samuelvbt.casulo.workspace.api;

import dev.samuelvbt.casulo.shared.error.DomainException;
import dev.samuelvbt.casulo.workspace.domain.VisibilityGrantRepository;
import dev.samuelvbt.casulo.workspace.domain.VisibilityGrantStatus;
import dev.samuelvbt.casulo.workspace.domain.WorkspaceMember;
import dev.samuelvbt.casulo.workspace.domain.WorkspaceMemberRepository;
import dev.samuelvbt.casulo.workspace.domain.WorkspacePermission;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Porteiro dos espaços. Todo módulo de negócio pergunta aqui se a pessoa pode agir num espaço.
 *
 * <p>Quem não é membro recebe 404, não 403: assim ninguém descobre que uma família existe
 * testando ids.
 */
@Service
@Transactional(readOnly = true)
public class WorkspaceAccess {

    private final WorkspaceMemberRepository members;
    private final VisibilityGrantRepository grants;

    public WorkspaceAccess(WorkspaceMemberRepository members, VisibilityGrantRepository grants) {
        this.members = members;
        this.grants = grants;
    }

    public Membership requireMember(UUID workspaceId, UUID userId) {
        return toMembership(findMemberOrFail(workspaceId, userId));
    }

    public boolean isMember(UUID workspaceId, UUID userId) {
        return members.existsByWorkspaceIdAndUserId(workspaceId, userId);
    }

    public Membership requirePermission(UUID workspaceId, UUID userId, WorkspacePermission permission) {
        WorkspaceMember member = findMemberOrFail(workspaceId, userId);
        if (!member.has(permission)) {
            throw DomainException.forbidden("PERMISSION_DENIED", "Seu papel nesta família não permite esta ação.");
        }
        return toMembership(member);
    }

    /** Regra de privacidade: dados individuais só aparecem para a própria pessoa ou com compartilhamento ativo. */
    public boolean canSeeIndividualDataOf(UUID workspaceId, UUID viewerUserId, UUID dataOwnerUserId) {
        if (viewerUserId.equals(dataOwnerUserId)) {
            return true;
        }
        return grants.existsByWorkspaceIdAndDataOwnerUserIdAndViewerUserIdAndStatusIn(
                workspaceId, dataOwnerUserId, viewerUserId, List.of(VisibilityGrantStatus.ACTIVE));
    }

    private WorkspaceMember findMemberOrFail(UUID workspaceId, UUID userId) {
        return members.findByWorkspaceIdAndUserId(workspaceId, userId)
                .orElseThrow(() -> DomainException.notFound("WORKSPACE_NOT_FOUND", "Família não encontrada."));
    }

    private static Membership toMembership(WorkspaceMember member) {
        return new Membership(member.getWorkspaceId(), member.getUserId(), member.getRole());
    }
}
