package dev.samuelvbt.casulo.workspace.application;

import dev.samuelvbt.casulo.identity.api.UserDirectory;
import dev.samuelvbt.casulo.identity.api.UserSummary;
import dev.samuelvbt.casulo.shared.config.AppProperties;
import dev.samuelvbt.casulo.shared.error.DomainException;
import dev.samuelvbt.casulo.workspace.api.Membership;
import dev.samuelvbt.casulo.workspace.api.WorkspaceAccess;
import dev.samuelvbt.casulo.workspace.domain.VisibilityGrant;
import dev.samuelvbt.casulo.workspace.domain.VisibilityGrantRepository;
import dev.samuelvbt.casulo.workspace.domain.VisibilityGrantStatus;
import dev.samuelvbt.casulo.workspace.domain.Workspace;
import dev.samuelvbt.casulo.workspace.domain.WorkspacePermission;
import dev.samuelvbt.casulo.workspace.domain.WorkspaceRepository;
import dev.samuelvbt.casulo.workspace.domain.WorkspaceRole;
import java.time.Clock;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Compartilhamento de duas chaves. Chave 1: o OWNER da família pede. Chave 2: o dono dos dados
 * aceita a versão atual do termo. O dono dos dados (ou o OWNER) pode revogar quando quiser.
 */
@Service
@Transactional
public class VisibilityGrantService {

    private final VisibilityGrantRepository grants;
    private final WorkspaceRepository workspaces;
    private final WorkspaceAccess access;
    private final UserDirectory userDirectory;
    private final AppProperties properties;
    private final Clock clock;

    public VisibilityGrantService(
            VisibilityGrantRepository grants,
            WorkspaceRepository workspaces,
            WorkspaceAccess access,
            UserDirectory userDirectory,
            AppProperties properties,
            Clock clock) {
        this.grants = grants;
        this.workspaces = workspaces;
        this.access = access;
        this.userDirectory = userDirectory;
        this.properties = properties;
        this.clock = clock;
    }

    public String currentTermsVersion() {
        return properties.privacyTermsVersion();
    }

    public GrantView request(UUID workspaceId, UUID actorUserId, UUID dataOwnerUserId, UUID viewerUserId) {
        access.requirePermission(workspaceId, actorUserId, WorkspacePermission.REQUEST_VISIBILITY);
        ensureFamily(workspaceId);
        ensureIsMember(workspaceId, dataOwnerUserId);
        ensureIsMember(workspaceId, viewerUserId);
        ensureNoOpenGrant(workspaceId, dataOwnerUserId, viewerUserId);
        VisibilityGrant grant = grants.save(new VisibilityGrant(workspaceId, dataOwnerUserId, viewerUserId, actorUserId));
        return toViews(List.of(grant)).getFirst();
    }

    @Transactional(readOnly = true)
    public List<GrantView> pendingConsentOf(UUID userId) {
        return toViews(grants.findByDataOwnerUserIdAndStatus(userId, VisibilityGrantStatus.PENDING_CONSENT));
    }

    @Transactional(readOnly = true)
    public List<GrantView> listFor(UUID workspaceId, UUID userId) {
        Membership membership = access.requireMember(workspaceId, userId);
        boolean seesAll = membership.role() == WorkspaceRole.OWNER;
        List<VisibilityGrant> visible = grants.findByWorkspaceId(workspaceId).stream()
                .filter(grant -> seesAll || grant.involves(userId))
                .toList();
        return toViews(visible);
    }

    public GrantView consent(UUID grantId, UUID userId, String acceptedTermsVersion) {
        if (!currentTermsVersion().equals(acceptedTermsVersion)) {
            throw DomainException.businessRule("OUTDATED_TERMS", "Leia e aceite a versão atual do termo.");
        }
        VisibilityGrant grant = findOwnedBy(grantId, userId);
        grant.consent(acceptedTermsVersion, clock.instant());
        return toViews(List.of(grant)).getFirst();
    }

    public GrantView decline(UUID grantId, UUID userId) {
        VisibilityGrant grant = findOwnedBy(grantId, userId);
        grant.decline(clock.instant());
        return toViews(List.of(grant)).getFirst();
    }

    public GrantView revoke(UUID grantId, UUID userId) {
        VisibilityGrant grant = findGrant(grantId);
        Membership membership = access.requireMember(grant.getWorkspaceId(), userId);
        boolean isDataOwner = grant.getDataOwnerUserId().equals(userId);
        boolean isWorkspaceOwner = membership.role() == WorkspaceRole.OWNER;
        if (!isDataOwner && !isWorkspaceOwner) {
            throw DomainException.forbidden("PERMISSION_DENIED", "Só o dono dos dados ou da família pode revogar.");
        }
        grant.revoke(clock.instant());
        return toViews(List.of(grant)).getFirst();
    }

    private void ensureFamily(UUID workspaceId) {
        Workspace workspace = workspaces.findById(workspaceId).orElseThrow();
        if (workspace.isPersonal()) {
            throw DomainException.businessRule("PERSONAL_WORKSPACE", "O espaço pessoal não tem compartilhamento.");
        }
    }

    /**
     * Usa uma checagem booleana em vez de capturar a exceção de {@code requireMember}: uma exceção
     * que atravessa um método {@code @Transactional} marca a transação inteira para rollback,
     * mesmo que alguém a capture depois.
     */
    private void ensureIsMember(UUID workspaceId, UUID userId) {
        if (!access.isMember(workspaceId, userId)) {
            throw DomainException.businessRule("NOT_A_MEMBER", "As duas pessoas precisam fazer parte da família.");
        }
    }

    private void ensureNoOpenGrant(UUID workspaceId, UUID dataOwnerUserId, UUID viewerUserId) {
        boolean exists = grants.existsByWorkspaceIdAndDataOwnerUserIdAndViewerUserIdAndStatusIn(
                workspaceId, dataOwnerUserId, viewerUserId,
                List.of(VisibilityGrantStatus.PENDING_CONSENT, VisibilityGrantStatus.ACTIVE));
        if (exists) {
            throw DomainException.conflict("GRANT_ALREADY_OPEN", "Já existe um pedido aberto para essas pessoas.");
        }
    }

    /** Só o dono dos dados responde ao pedido. Para os outros, o pedido "não existe". */
    private VisibilityGrant findOwnedBy(UUID grantId, UUID userId) {
        VisibilityGrant grant = findGrant(grantId);
        if (!grant.getDataOwnerUserId().equals(userId)) {
            throw grantNotFound();
        }
        return grant;
    }

    private VisibilityGrant findGrant(UUID grantId) {
        return grants.findById(grantId).orElseThrow(VisibilityGrantService::grantNotFound);
    }

    private List<GrantView> toViews(List<VisibilityGrant> list) {
        Map<UUID, UserSummary> users = userDirectory.findAllById(list.stream()
                .flatMap(grant -> Stream.of(grant.getDataOwnerUserId(), grant.getViewerUserId()))
                .collect(Collectors.toSet()));
        Map<UUID, String> workspaceNames = workspaces.findAllById(list.stream()
                        .map(VisibilityGrant::getWorkspaceId).collect(Collectors.toSet())).stream()
                .collect(Collectors.toMap(Workspace::getId, Workspace::getName));
        return list.stream()
                .map(grant -> toView(grant, users, workspaceNames))
                .toList();
    }

    private static GrantView toView(VisibilityGrant grant, Map<UUID, UserSummary> users, Map<UUID, String> workspaceNames) {
        return new GrantView(
                grant.getId(),
                grant.getWorkspaceId(),
                workspaceNames.get(grant.getWorkspaceId()),
                grant.getDataOwnerUserId(),
                nameOf(users, grant.getDataOwnerUserId()),
                grant.getViewerUserId(),
                nameOf(users, grant.getViewerUserId()),
                grant.getStatus(),
                grant.getTermsVersion(),
                grant.getConsentedAt(),
                grant.getRevokedAt());
    }

    private static String nameOf(Map<UUID, UserSummary> users, UUID userId) {
        UserSummary user = users.get(userId);
        return user == null ? "" : user.name();
    }

    private static DomainException grantNotFound() {
        return DomainException.notFound("GRANT_NOT_FOUND", "Pedido de compartilhamento não encontrado.");
    }
}
