package dev.samuelvbt.casulo.workspace.application;

import dev.samuelvbt.casulo.identity.api.UserDirectory;
import dev.samuelvbt.casulo.identity.api.UserSummary;
import dev.samuelvbt.casulo.shared.config.AppProperties;
import dev.samuelvbt.casulo.shared.error.DomainException;
import dev.samuelvbt.casulo.shared.security.SecureTokens;
import dev.samuelvbt.casulo.workspace.api.InvitationCreated;
import dev.samuelvbt.casulo.workspace.api.Membership;
import dev.samuelvbt.casulo.workspace.api.WorkspaceAccess;
import dev.samuelvbt.casulo.workspace.application.InvitationViews.CreatedInvitation;
import dev.samuelvbt.casulo.workspace.application.InvitationViews.PendingInvitation;
import dev.samuelvbt.casulo.workspace.application.WorkspaceViews.WorkspaceSummary;
import dev.samuelvbt.casulo.workspace.domain.Invitation;
import dev.samuelvbt.casulo.workspace.domain.InvitationRepository;
import dev.samuelvbt.casulo.workspace.domain.InvitationStatus;
import dev.samuelvbt.casulo.workspace.domain.Workspace;
import dev.samuelvbt.casulo.workspace.domain.WorkspaceMember;
import dev.samuelvbt.casulo.workspace.domain.WorkspaceMemberRepository;
import dev.samuelvbt.casulo.workspace.domain.WorkspacePermission;
import dev.samuelvbt.casulo.workspace.domain.WorkspaceRepository;
import dev.samuelvbt.casulo.workspace.domain.WorkspaceRole;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Convites: por código público (para uma pessoa) ou por link (uso único). */
@Service
@Transactional
public class InvitationService {

    private final InvitationRepository invitations;
    private final WorkspaceRepository workspaces;
    private final WorkspaceMemberRepository members;
    private final WorkspaceAccess access;
    private final UserDirectory userDirectory;
    private final ApplicationEventPublisher events;
    private final AppProperties properties;
    private final Clock clock;

    public InvitationService(
            InvitationRepository invitations,
            WorkspaceRepository workspaces,
            WorkspaceMemberRepository members,
            WorkspaceAccess access,
            UserDirectory userDirectory,
            ApplicationEventPublisher events,
            AppProperties properties,
            Clock clock) {
        this.invitations = invitations;
        this.workspaces = workspaces;
        this.members = members;
        this.access = access;
        this.userDirectory = userDirectory;
        this.events = events;
        this.properties = properties;
        this.clock = clock;
    }

    public CreatedInvitation invite(UUID workspaceId, UUID actorUserId, WorkspaceRole role, String inviteePublicCode) {
        Membership actor = access.requirePermission(workspaceId, actorUserId, WorkspacePermission.INVITE_MEMBERS);
        Workspace workspace = findWorkspace(workspaceId);
        ensureInvitable(workspace, actor, role);
        Instant expiresAt = clock.instant().plus(properties.invitationTtl());
        if (inviteePublicCode == null || inviteePublicCode.isBlank()) {
            return inviteByLink(workspace, actorUserId, role, expiresAt);
        }
        return invitePerson(workspace, actorUserId, role, inviteePublicCode, expiresAt);
    }

    @Transactional(readOnly = true)
    public List<PendingInvitation> pendingFor(UUID userId) {
        Instant now = clock.instant();
        List<Invitation> open = invitations.findByInviteeUserIdAndStatus(userId, InvitationStatus.PENDING).stream()
                .filter(invitation -> invitation.isOpen(now))
                .toList();
        Map<UUID, Workspace> workspaceById = workspacesOf(open);
        Map<UUID, UserSummary> inviters = userDirectory.findAllById(
                open.stream().map(Invitation::getInvitedByUserId).toList());
        return open.stream()
                .map(invitation -> toPending(invitation, workspaceById, inviters))
                .toList();
    }

    public WorkspaceSummary accept(UUID invitationId, UUID userId) {
        Invitation invitation = findAddressedTo(invitationId, userId);
        return join(invitation, userId);
    }

    public void reject(UUID invitationId, UUID userId) {
        findAddressedTo(invitationId, userId).reject(clock.instant());
    }

    public WorkspaceSummary acceptLink(String rawToken, UUID userId) {
        Invitation invitation = invitations.findByTokenHash(SecureTokens.hash(rawToken))
                .orElseThrow(InvitationService::invitationNotFound);
        return join(invitation, userId);
    }

    public void revoke(UUID workspaceId, UUID actorUserId, UUID invitationId) {
        access.requirePermission(workspaceId, actorUserId, WorkspacePermission.INVITE_MEMBERS);
        Invitation invitation = invitations.findById(invitationId)
                .filter(candidate -> candidate.getWorkspaceId().equals(workspaceId))
                .orElseThrow(InvitationService::invitationNotFound);
        invitation.revoke(clock.instant());
    }

    private CreatedInvitation inviteByLink(Workspace workspace, UUID actorUserId, WorkspaceRole role, Instant expiresAt) {
        String rawToken = SecureTokens.newToken();
        Invitation invitation = invitations.save(
                Invitation.byLink(workspace.getId(), actorUserId, SecureTokens.hash(rawToken), role, expiresAt));
        String linkUrl = properties.frontendBaseUrl() + "/convite?token=" + rawToken;
        return new CreatedInvitation(invitation.getId(), role, expiresAt, null, rawToken, linkUrl);
    }

    private CreatedInvitation invitePerson(Workspace workspace, UUID actorUserId, WorkspaceRole role,
                                           String inviteePublicCode, Instant expiresAt) {
        UserSummary invitee = userDirectory.findByPublicCode(inviteePublicCode)
                .orElseThrow(() -> DomainException.notFound("USER_NOT_FOUND", "Nenhuma pessoa com esse código."));
        ensureNotMemberYet(workspace.getId(), invitee.id());
        ensureNoOpenInvitation(workspace.getId(), invitee.id());
        Invitation invitation = invitations.save(
                Invitation.forPerson(workspace.getId(), actorUserId, invitee.id(), role, expiresAt));
        String inviterName = userDirectory.findById(actorUserId).map(UserSummary::name).orElse("");
        events.publishEvent(new InvitationCreated(invitation.getId(), invitee.id(), workspace.getName(), inviterName));
        return new CreatedInvitation(invitation.getId(), role, expiresAt, invitee.name(), null, null);
    }

    private WorkspaceSummary join(Invitation invitation, UUID userId) {
        ensureNotMemberYet(invitation.getWorkspaceId(), userId);
        invitation.accept(userId, clock.instant());
        members.save(new WorkspaceMember(invitation.getWorkspaceId(), userId, invitation.getRole()));
        Workspace workspace = findWorkspace(invitation.getWorkspaceId());
        return new WorkspaceSummary(workspace.getId(), workspace.getName(), workspace.getType(), invitation.getRole());
    }

    private void ensureInvitable(Workspace workspace, Membership actor, WorkspaceRole role) {
        if (workspace.isPersonal()) {
            throw DomainException.businessRule("PERSONAL_WORKSPACE", "O espaço pessoal não aceita convites.");
        }
        if (!actor.role().canAssign(role)) {
            throw DomainException.forbidden("ROLE_NOT_ASSIGNABLE", "Você não pode convidar alguém com esse papel.");
        }
    }

    private void ensureNotMemberYet(UUID workspaceId, UUID userId) {
        if (members.existsByWorkspaceIdAndUserId(workspaceId, userId)) {
            throw DomainException.conflict("ALREADY_MEMBER", "Essa pessoa já faz parte da família.");
        }
    }

    private void ensureNoOpenInvitation(UUID workspaceId, UUID inviteeUserId) {
        if (invitations.existsByWorkspaceIdAndInviteeUserIdAndStatus(workspaceId, inviteeUserId, InvitationStatus.PENDING)) {
            throw DomainException.conflict("INVITATION_ALREADY_SENT", "Já existe um convite pendente para essa pessoa.");
        }
    }

    private Invitation findAddressedTo(UUID invitationId, UUID userId) {
        return invitations.findById(invitationId)
                .filter(invitation -> invitation.isAddressedTo(userId))
                .orElseThrow(InvitationService::invitationNotFound);
    }

    private Workspace findWorkspace(UUID workspaceId) {
        return workspaces.findById(workspaceId)
                .orElseThrow(() -> DomainException.notFound("WORKSPACE_NOT_FOUND", "Família não encontrada."));
    }

    private Map<UUID, Workspace> workspacesOf(List<Invitation> list) {
        return workspaces.findAllById(list.stream().map(Invitation::getWorkspaceId).toList()).stream()
                .collect(Collectors.toMap(Workspace::getId, workspace -> workspace));
    }

    private static PendingInvitation toPending(Invitation invitation, Map<UUID, Workspace> workspaceById,
                                               Map<UUID, UserSummary> inviters) {
        Workspace workspace = workspaceById.get(invitation.getWorkspaceId());
        UserSummary inviter = inviters.get(invitation.getInvitedByUserId());
        return new PendingInvitation(invitation.getId(), workspace.getId(), workspace.getName(),
                inviter == null ? "" : inviter.name(), invitation.getRole(), invitation.getExpiresAt());
    }

    private static DomainException invitationNotFound() {
        return DomainException.notFound("INVITATION_NOT_FOUND", "Convite não encontrado.");
    }
}
