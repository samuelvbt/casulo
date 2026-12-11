package dev.samuelvbt.casulo.workspace.web;

import dev.samuelvbt.casulo.shared.security.CurrentUser;
import dev.samuelvbt.casulo.workspace.application.WorkspaceService;
import dev.samuelvbt.casulo.workspace.application.WorkspaceViews.MemberView;
import dev.samuelvbt.casulo.workspace.application.WorkspaceViews.WorkspaceDetails;
import dev.samuelvbt.casulo.workspace.application.WorkspaceViews.WorkspaceSummary;
import dev.samuelvbt.casulo.workspace.web.WorkspaceRequests.ChangeRoleRequest;
import dev.samuelvbt.casulo.workspace.web.WorkspaceRequests.CreateFamilyRequest;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/workspaces")
public class WorkspaceController {

    private final WorkspaceService workspaces;

    public WorkspaceController(WorkspaceService workspaces) {
        this.workspaces = workspaces;
    }

    @GetMapping
    public List<WorkspaceSummary> listMine(@AuthenticationPrincipal Jwt jwt) {
        return workspaces.listFor(CurrentUser.idOf(jwt));
    }

    @PostMapping
    public ResponseEntity<WorkspaceSummary> createFamily(@AuthenticationPrincipal Jwt jwt,
                                                         @Valid @RequestBody CreateFamilyRequest request) {
        WorkspaceSummary created = workspaces.createFamily(CurrentUser.idOf(jwt), request.name());
        return ResponseEntity.created(URI.create("/api/v1/workspaces/" + created.id())).body(created);
    }

    @GetMapping("/{workspaceId}")
    public WorkspaceDetails details(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID workspaceId) {
        return workspaces.getDetails(workspaceId, CurrentUser.idOf(jwt));
    }

    @PatchMapping("/{workspaceId}/members/{userId}")
    public MemberView changeRole(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID workspaceId,
                                 @PathVariable UUID userId, @Valid @RequestBody ChangeRoleRequest request) {
        return workspaces.changeRole(workspaceId, CurrentUser.idOf(jwt), userId, request.role());
    }

    @DeleteMapping("/{workspaceId}/members/{userId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void removeMember(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID workspaceId, @PathVariable UUID userId) {
        workspaces.removeMember(workspaceId, CurrentUser.idOf(jwt), userId);
    }
}
