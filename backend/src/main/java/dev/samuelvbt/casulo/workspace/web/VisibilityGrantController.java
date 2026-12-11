package dev.samuelvbt.casulo.workspace.web;

import dev.samuelvbt.casulo.shared.security.CurrentUser;
import dev.samuelvbt.casulo.workspace.application.GrantView;
import dev.samuelvbt.casulo.workspace.application.VisibilityGrantService;
import dev.samuelvbt.casulo.workspace.web.WorkspaceRequests.ConsentRequest;
import dev.samuelvbt.casulo.workspace.web.WorkspaceRequests.RequestVisibilityRequest;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1")
public class VisibilityGrantController {

    private final VisibilityGrantService grants;

    public VisibilityGrantController(VisibilityGrantService grants) {
        this.grants = grants;
    }

    public record TermsResponse(String version) {
    }

    @GetMapping("/visibility-grants/terms")
    public TermsResponse currentTerms() {
        return new TermsResponse(grants.currentTermsVersion());
    }

    @PostMapping("/workspaces/{workspaceId}/visibility-grants")
    @ResponseStatus(HttpStatus.CREATED)
    public GrantView request(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID workspaceId,
                             @Valid @RequestBody RequestVisibilityRequest request) {
        return grants.request(workspaceId, CurrentUser.idOf(jwt), request.dataOwnerUserId(), request.viewerUserId());
    }

    @GetMapping("/workspaces/{workspaceId}/visibility-grants")
    public List<GrantView> listForWorkspace(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID workspaceId) {
        return grants.listFor(workspaceId, CurrentUser.idOf(jwt));
    }

    @GetMapping("/visibility-grants/pending")
    public List<GrantView> pendingConsent(@AuthenticationPrincipal Jwt jwt) {
        return grants.pendingConsentOf(CurrentUser.idOf(jwt));
    }

    @PostMapping("/visibility-grants/{grantId}/consent")
    public GrantView consent(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID grantId,
                             @Valid @RequestBody ConsentRequest request) {
        return grants.consent(grantId, CurrentUser.idOf(jwt), request.termsVersion());
    }

    @PostMapping("/visibility-grants/{grantId}/decline")
    public GrantView decline(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID grantId) {
        return grants.decline(grantId, CurrentUser.idOf(jwt));
    }

    @PostMapping("/visibility-grants/{grantId}/revoke")
    public GrantView revoke(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID grantId) {
        return grants.revoke(grantId, CurrentUser.idOf(jwt));
    }
}
