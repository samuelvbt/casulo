package dev.samuelvbt.casulo.workspace.application;

import dev.samuelvbt.casulo.identity.api.UserDirectory;
import dev.samuelvbt.casulo.identity.api.UserSummary;
import dev.samuelvbt.casulo.shared.error.DomainException;
import dev.samuelvbt.casulo.workspace.api.Membership;
import dev.samuelvbt.casulo.workspace.api.MembershipEnded;
import dev.samuelvbt.casulo.workspace.api.WorkspaceAccess;
import dev.samuelvbt.casulo.workspace.api.WorkspaceCreated;
import dev.samuelvbt.casulo.workspace.application.WorkspaceViews.MemberView;
import dev.samuelvbt.casulo.workspace.application.WorkspaceViews.WorkspaceDetails;
import dev.samuelvbt.casulo.workspace.application.WorkspaceViews.WorkspaceSummary;
import dev.samuelvbt.casulo.workspace.domain.VisibilityGrant;
import dev.samuelvbt.casulo.workspace.domain.VisibilityGrantRepository;
import dev.samuelvbt.casulo.workspace.domain.Workspace;
import dev.samuelvbt.casulo.workspace.domain.WorkspaceMember;
import dev.samuelvbt.casulo.workspace.domain.WorkspaceMemberRepository;
import dev.samuelvbt.casulo.workspace.domain.WorkspacePermission;
import dev.samuelvbt.casulo.workspace.domain.WorkspaceRepository;
import dev.samuelvbt.casulo.workspace.domain.WorkspaceRole;
import java.time.Clock;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class WorkspaceService {

    private final WorkspaceRepository workspaces;
    private final WorkspaceMemberRepository members;
    private final VisibilityGrantRepository grants;
    private final WorkspaceAccess access;
    private final UserDirectory userDirectory;
    private final Clock clock;
    private final ApplicationEventPublisher events;

    public WorkspaceService(
            WorkspaceRepository workspaces,
            WorkspaceMemberRepository members,
            VisibilityGrantRepository grants,
            WorkspaceAccess access,
            UserDirectory userDirectory,
            Clock clock,
            ApplicationEventPublisher events) {
        this.workspaces = workspaces;
        this.members = members;
        this.grants = grants;
        this.access = access;
        this.userDirectory = userDirectory;
        this.clock = clock;
        this.events = events;
    }

    public void createPersonalWorkspace(UUID userId) {
        Workspace personal = workspaces.save(Workspace.personalOf(userId));
        members.save(new WorkspaceMember(personal.getId(), userId, WorkspaceRole.OWNER));
        events.publishEvent(new WorkspaceCreated(personal.getId()));
    }

    public WorkspaceSummary createFamily(UUID ownerUserId, String name) {
        Workspace family = workspaces.save(Workspace.family(name, ownerUserId));
        members.save(new WorkspaceMember(family.getId(), ownerUserId, WorkspaceRole.OWNER));
        events.publishEvent(new WorkspaceCreated(family.getId()));
        return new WorkspaceSummary(family.getId(), family.getName(), family.getType(), WorkspaceRole.OWNER);
    }

    @Transactional(readOnly = true)
    public List<WorkspaceSummary> listFor(UUID userId) {
        Map<UUID, WorkspaceRole> roleByWorkspace = members.findByUserId(userId).stream()
                .collect(Collectors.toMap(WorkspaceMember::getWorkspaceId, WorkspaceMember::getRole));
        return workspaces.findAllById(roleByWorkspace.keySet()).stream()
                .map(workspace -> toSummary(workspace, roleByWorkspace.get(workspace.getId())))
                .sorted(Comparator.comparing(WorkspaceSummary::type).thenComparing(WorkspaceSummary::name))
                .toList();
    }

    @Transactional(readOnly = true)
    public WorkspaceDetails getDetails(UUID workspaceId, UUID userId) {
        Membership membership = access.requireMember(workspaceId, userId);
        Workspace workspace = findWorkspace(workspaceId);
        List<MemberView> memberViews = memberViewsOf(workspaceId);
        return new WorkspaceDetails(workspace.getId(), workspace.getName(), workspace.getType(), membership.role(), memberViews);
    }

    public MemberView changeRole(UUID workspaceId, UUID actorUserId, UUID targetUserId, WorkspaceRole newRole) {
        Membership actor = access.requirePermission(workspaceId, actorUserId, WorkspacePermission.MANAGE_MEMBERS);
        WorkspaceMember target = findMember(workspaceId, targetUserId);
        ensureCanManage(actor, target);
        if (!actor.role().canAssign(newRole)) {
            throw DomainException.forbidden("ROLE_NOT_ASSIGNABLE", "Você não pode dar esse papel.");
        }
        target.changeRole(newRole);
        UserSummary user = userDirectory.findById(targetUserId).orElseThrow();
        return new MemberView(targetUserId, user.name(), user.publicCode(), newRole);
    }

    public void removeMember(UUID workspaceId, UUID actorUserId, UUID targetUserId) {
        access.requireMember(workspaceId, actorUserId);
        WorkspaceMember target = findMember(workspaceId, targetUserId);
        if (actorUserId.equals(targetUserId)) {
            leave(target);
        } else {
            Membership actor = access.requirePermission(workspaceId, actorUserId, WorkspacePermission.MANAGE_MEMBERS);
            ensureCanManage(actor, target);
        }
        revokeGrantsInvolving(workspaceId, targetUserId);
        events.publishEvent(new MembershipEnded(workspaceId, targetUserId));
        members.delete(target);
    }

    private void leave(WorkspaceMember member) {
        if (member.getRole() == WorkspaceRole.OWNER) {
            throw DomainException.businessRule("OWNER_CANNOT_LEAVE", "O dono não pode sair da própria família.");
        }
    }

    private void ensureCanManage(Membership actor, WorkspaceMember target) {
        if (!actor.role().canManage(target.getRole())) {
            throw DomainException.forbidden("MEMBER_NOT_MANAGEABLE", "Você não pode alterar esta pessoa.");
        }
    }

    private void revokeGrantsInvolving(UUID workspaceId, UUID userId) {
        grants.findByWorkspaceId(workspaceId).stream()
                .filter(VisibilityGrant::isOpen)
                .filter(grant -> grant.involves(userId))
                .forEach(grant -> grant.revoke(clock.instant()));
    }

    private List<MemberView> memberViewsOf(UUID workspaceId) {
        List<WorkspaceMember> workspaceMembers = members.findByWorkspaceId(workspaceId);
        Map<UUID, UserSummary> users = userDirectory.findAllById(
                workspaceMembers.stream().map(WorkspaceMember::getUserId).toList());
        return workspaceMembers.stream()
                .map(member -> toMemberView(member, users.get(member.getUserId())))
                .sorted(Comparator.comparing(MemberView::role).thenComparing(MemberView::name))
                .toList();
    }

    private WorkspaceMember findMember(UUID workspaceId, UUID userId) {
        return members.findByWorkspaceIdAndUserId(workspaceId, userId)
                .orElseThrow(() -> DomainException.notFound("MEMBER_NOT_FOUND", "Pessoa não faz parte desta família."));
    }

    private Workspace findWorkspace(UUID workspaceId) {
        return workspaces.findById(workspaceId)
                .orElseThrow(() -> DomainException.notFound("WORKSPACE_NOT_FOUND", "Família não encontrada."));
    }

    private static WorkspaceSummary toSummary(Workspace workspace, WorkspaceRole role) {
        return new WorkspaceSummary(workspace.getId(), workspace.getName(), workspace.getType(), role);
    }

    private static MemberView toMemberView(WorkspaceMember member, UserSummary user) {
        return new MemberView(member.getUserId(), user.name(), user.publicCode(), member.getRole());
    }
}
