package dev.samuelvbt.casulo.finance.application;

import dev.samuelvbt.casulo.workspace.api.WorkspaceCreated;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/**
 * Copia as categorias padrão para todo espaço que nasce.
 *
 * <p>{@code @EventListener} comum, de propósito: roda na mesma transação da criação do espaço.
 * Se a cópia falhar, o espaço (e, no cadastro, a conta) é desfeito. Nunca fica espaço sem categorias.
 */
@Component
class DefaultCategoriesSeeder {

    private final CategoryService categories;

    DefaultCategoriesSeeder(CategoryService categories) {
        this.categories = categories;
    }

    @EventListener
    void on(WorkspaceCreated event) {
        categories.seedDefaults(event.workspaceId());
    }
}
