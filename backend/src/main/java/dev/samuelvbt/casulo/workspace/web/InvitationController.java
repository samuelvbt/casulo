package dev.samuelvbt.casulo.workspace.web;

import dev.samuelvbt.casulo.shared.security.CurrentUser;
import dev.samuelvbt.casulo.workspace.application.InvitationService;
import dev.samuelvbt.casulo.workspace.application.InvitationViews.CreatedInvitation;
import dev.samuelvbt.casulo.workspace.application.InvitationViews.PendingInvitation;
import dev.samuelvbt.casulo.workspace.application.WorkspaceViews.WorkspaceSummary;
import dev.samuelvbt.casulo.workspace.web.WorkspaceRequests.AcceptLinkRequest;
import dev.samuelvbt.casulo.workspace.web.WorkspaceRequests.CreateInvitationRequest;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1")
public class InvitationController {

    private final InvitationService invitations;

    public InvitationController(InvitationService invitations) {
        this.invitations = invitations;
    }

    @PostMapping("/workspaces/{workspaceId}/invitations")
    @ResponseStatus(HttpStatus.CREATED)
    public CreatedInvitation invite(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID workspaceId,
                                    @Valid @RequestBody CreateInvitationRequest request) {
        return invitations.invite(workspaceId, CurrentUser.idOf(jwt), request.role(), request.inviteeCode());
    }

    @DeleteMapping("/workspaces/{workspaceId}/invitations/{invitationId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void revoke(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID workspaceId, @PathVariable UUID invitationId) {
        invitations.revoke(workspaceId, CurrentUser.idOf(jwt), invitationId);
    }

    @GetMapping("/invitations/pending")
    public List<PendingInvitation> pending(@AuthenticationPrincipal Jwt jwt) {
        return invitations.pendingFor(CurrentUser.idOf(jwt));
    }

    @PostMapping("/invitations/accept-link")
    public WorkspaceSummary acceptLink(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody AcceptLinkRequest request) {
        return invitations.acceptLink(request.token(), CurrentUser.idOf(jwt));
    }

    @PostMapping("/invitations/{invitationId}/accept")
    public WorkspaceSummary accept(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID invitationId) {
        return invitations.accept(invitationId, CurrentUser.idOf(jwt));
    }

    @PostMapping("/invitations/{invitationId}/reject")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void reject(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID invitationId) {
        invitations.reject(invitationId, CurrentUser.idOf(jwt));
    }
}
