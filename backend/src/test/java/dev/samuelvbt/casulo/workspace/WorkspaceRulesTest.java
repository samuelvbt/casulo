package dev.samuelvbt.casulo.workspace;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import dev.samuelvbt.casulo.shared.error.DomainException;
import dev.samuelvbt.casulo.workspace.domain.Invitation;
import dev.samuelvbt.casulo.workspace.domain.InvitationStatus;
import dev.samuelvbt.casulo.workspace.domain.VisibilityGrant;
import dev.samuelvbt.casulo.workspace.domain.VisibilityGrantStatus;
import dev.samuelvbt.casulo.workspace.domain.WorkspacePermission;
import dev.samuelvbt.casulo.workspace.domain.WorkspaceRole;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/** Regras de domínio testadas sem Spring e sem banco: são só objetos Java. */
class WorkspaceRulesTest {

    private static final Instant NOW = Instant.parse("2026-12-11T12:00:00Z");

    @Test
    void viewerCannotCreateEntriesButMemberCan() {
        assertThat(WorkspacePermission.CREATE_ENTRIES.isGrantedTo(WorkspaceRole.VIEWER)).isFalse();
        assertThat(WorkspacePermission.CREATE_ENTRIES.isGrantedTo(WorkspaceRole.MEMBER)).isTrue();
    }

    @Test
    void onlyOwnerRequestsVisibility() {
        assertThat(WorkspacePermission.REQUEST_VISIBILITY.isGrantedTo(WorkspaceRole.OWNER)).isTrue();
        assertThat(WorkspacePermission.REQUEST_VISIBILITY.isGrantedTo(WorkspaceRole.ADMIN)).isFalse();
    }

    @Test
    void adminManagesMembersButNotOtherAdmins() {
        assertThat(WorkspaceRole.ADMIN.canManage(WorkspaceRole.MEMBER)).isTrue();
        assertThat(WorkspaceRole.ADMIN.canManage(WorkspaceRole.ADMIN)).isFalse();
        assertThat(WorkspaceRole.ADMIN.canAssign(WorkspaceRole.ADMIN)).isFalse();
        assertThat(WorkspaceRole.OWNER.canAssign(WorkspaceRole.ADMIN)).isTrue();
        assertThat(WorkspaceRole.OWNER.canAssign(WorkspaceRole.OWNER)).isFalse();
    }

    @Test
    void expiredInvitationCannotBeAccepted() {
        Invitation invitation = Invitation.byLink(UUID.randomUUID(), UUID.randomUUID(), "hash",
                WorkspaceRole.MEMBER, NOW.minus(Duration.ofMinutes(1)));

        assertThatThrownBy(() -> invitation.accept(UUID.randomUUID(), NOW))
                .isInstanceOf(DomainException.class)
                .hasMessageContaining("expirou");
        assertThat(invitation.getStatus()).isEqualTo(InvitationStatus.PENDING);
    }

    @Test
    void grantBecomesActiveOnlyAfterConsentAndCanBeRevoked() {
        VisibilityGrant grant = new VisibilityGrant(UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID());
        assertThat(grant.getStatus()).isEqualTo(VisibilityGrantStatus.PENDING_CONSENT);

        grant.consent("2026-12", NOW);
        assertThat(grant.getStatus()).isEqualTo(VisibilityGrantStatus.ACTIVE);
        assertThat(grant.getTermsVersion()).isEqualTo("2026-12");

        grant.revoke(NOW.plusSeconds(60));
        assertThat(grant.getStatus()).isEqualTo(VisibilityGrantStatus.REVOKED);
        assertThat(grant.isOpen()).isFalse();
    }

    @Test
    void grantNeedsTwoDifferentPeople() {
        UUID samePerson = UUID.randomUUID();

        assertThatThrownBy(() -> new VisibilityGrant(UUID.randomUUID(), samePerson, samePerson, UUID.randomUUID()))
                .isInstanceOf(DomainException.class);
    }
}
