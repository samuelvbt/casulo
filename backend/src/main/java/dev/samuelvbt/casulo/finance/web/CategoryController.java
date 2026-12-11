package dev.samuelvbt.casulo.finance.web;

import dev.samuelvbt.casulo.finance.application.CategoryService;
import dev.samuelvbt.casulo.finance.application.CategoryView;
import dev.samuelvbt.casulo.finance.web.CategoryRequests.CategoryRequest;
import dev.samuelvbt.casulo.shared.security.CurrentUser;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/workspaces/{workspaceId}/categories")
public class CategoryController {

    private final CategoryService categories;

    public CategoryController(CategoryService categories) {
        this.categories = categories;
    }

    @GetMapping
    public List<CategoryView> list(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID workspaceId) {
        return categories.list(workspaceId, CurrentUser.idOf(jwt));
    }

    @PostMapping
    public ResponseEntity<CategoryView> create(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID workspaceId,
                                               @Valid @RequestBody CategoryRequest request) {
        CategoryView created = categories.create(workspaceId, CurrentUser.idOf(jwt), request.name(), request.color(),
                request.monthlyBudget().toMoney());
        return ResponseEntity.created(URI.create("/api/v1/workspaces/" + workspaceId + "/categories/" + created.id()))
                .body(created);
    }

    @PutMapping("/{categoryId}")
    public CategoryView update(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID workspaceId,
                               @PathVariable UUID categoryId, @Valid @RequestBody CategoryRequest request) {
        return categories.update(workspaceId, CurrentUser.idOf(jwt), categoryId, request.name(), request.color(),
                request.monthlyBudget().toMoney());
    }

    @PostMapping("/{categoryId}/archive")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void archive(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID workspaceId, @PathVariable UUID categoryId) {
        categories.archive(workspaceId, CurrentUser.idOf(jwt), categoryId);
    }
}
