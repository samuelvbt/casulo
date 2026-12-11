package dev.samuelvbt.casulo.finance.application;

import dev.samuelvbt.casulo.finance.domain.Category;
import dev.samuelvbt.casulo.finance.domain.CategoryRepository;
import dev.samuelvbt.casulo.finance.domain.DefaultCategories;
import dev.samuelvbt.casulo.shared.domain.Money;
import dev.samuelvbt.casulo.shared.error.DomainException;
import dev.samuelvbt.casulo.workspace.api.WorkspaceAccess;
import dev.samuelvbt.casulo.workspace.domain.WorkspacePermission;
import java.time.Clock;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class CategoryService {

    private final CategoryRepository categories;
    private final WorkspaceAccess access;
    private final Clock clock;

    public CategoryService(CategoryRepository categories, WorkspaceAccess access, Clock clock) {
        this.categories = categories;
        this.access = access;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public List<CategoryView> list(UUID workspaceId, UUID userId) {
        access.requireMember(workspaceId, userId);
        return categories.findByWorkspaceIdAndArchivedAtIsNullOrderByNameAsc(workspaceId).stream()
                .map(CategoryView::of)
                .toList();
    }

    public CategoryView create(UUID workspaceId, UUID userId, String name, String color, Money monthlyBudget) {
        access.requirePermission(workspaceId, userId, WorkspacePermission.MANAGE_FAMILY_RECORDS);
        ensureNameFree(workspaceId, name, null);
        return CategoryView.of(categories.save(new Category(workspaceId, name, color, monthlyBudget)));
    }

    public CategoryView update(UUID workspaceId, UUID userId, UUID categoryId, String name, String color,
                               Money monthlyBudget) {
        access.requirePermission(workspaceId, userId, WorkspacePermission.MANAGE_FAMILY_RECORDS);
        Category category = findActive(workspaceId, categoryId);
        ensureNameFree(workspaceId, name, categoryId);
        category.rename(name);
        category.recolor(color);
        category.changeBudget(monthlyBudget);
        categories.flush();
        return CategoryView.of(category);
    }

    public void archive(UUID workspaceId, UUID userId, UUID categoryId) {
        access.requirePermission(workspaceId, userId, WorkspacePermission.MANAGE_FAMILY_RECORDS);
        findActive(workspaceId, categoryId).archive(clock.instant());
    }

    /** Chamado na transação de criação do espaço; se falhar, o espaço não nasce. */
    void seedDefaults(UUID workspaceId) {
        categories.saveAll(DefaultCategories.ALL.stream()
                .map(d -> new Category(workspaceId, d.name(), d.color(), Money.zero(Money.BRL)))
                .toList());
    }

    private Category findActive(UUID workspaceId, UUID categoryId) {
        return categories.findByIdAndWorkspaceIdAndArchivedAtIsNull(categoryId, workspaceId)
                .orElseThrow(() -> DomainException.notFound("CATEGORY_NOT_FOUND", "Categoria não encontrada."));
    }

    private void ensureNameFree(UUID workspaceId, String name, UUID ignoredCategoryId) {
        boolean taken = categories.findByWorkspaceIdAndNameIgnoreCaseAndArchivedAtIsNull(workspaceId, name.strip())
                .stream()
                .anyMatch(other -> !other.getId().equals(ignoredCategoryId));
        if (taken) {
            throw DomainException.conflict("CATEGORY_NAME_TAKEN", "Já existe uma categoria ativa com esse nome.");
        }
    }
}
